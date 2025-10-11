package com.example.mycall.ui.blocking

import android.Manifest
import android.app.Dialog
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.Window
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.mycall.R
import com.example.mycall.data.contact.Contact
import com.example.mycall.data.contact.ContactCache
import com.example.mycall.data.contact.ContactHelper
import com.example.mycall.databinding.DialogAddNumberBinding
import com.example.mycall.ui.recents.CallLogEntry
import com.example.mycall.ui.recents.RecentsHelper
import com.example.mycall.utils.SoundManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Dialog thêm số vào danh sách chặn với iOS-like design
 */
class AddNumberDialog(
    private val activity: AppCompatActivity,
    private val onNumberAdded: (String) -> Unit,
    private val onCancelClick: (() -> Unit)? = null
) : Dialog(activity) {
    
    private lateinit var binding: DialogAddNumberBinding
    private lateinit var soundManager: SoundManager
    private lateinit var contactHelper: ContactHelper
    private lateinit var contactCache: ContactCache
    private lateinit var recentsHelper: RecentsHelper
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Remove default dialog styling
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        
        // Inflate custom layout
        binding = DialogAddNumberBinding.inflate(LayoutInflater.from(context))
        setContentView(binding.root)
        
        // Initialize helpers
        soundManager = SoundManager.getInstance(activity)
        contactHelper = ContactHelper(activity)
        contactCache = ContactCache(activity)
        recentsHelper = RecentsHelper(activity)
        
        // Set dialog properties
        setCancelable(true)
        setCanceledOnTouchOutside(true)
        
        // Handle dialog cancellation (back button or touch outside)
        setOnCancelListener {
            onCancelClick?.invoke()
        }
        
        setupViews()
        
        // Set dialog window properties for iOS-like appearance
        window?.let { window ->
            val layoutParams = window.attributes
            layoutParams.width = (context.resources.displayMetrics.widthPixels * 0.85).toInt()
            window.attributes = layoutParams
        }
    }
    
    private fun setupViews() {
        // Text watcher for phone number input
        binding.etPhoneNumber.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                // Play sound when user types
                if (count > 0) {
                    soundManager.playKeyClickSound()
                }
            }
            
            override fun afterTextChanged(s: Editable?) {
                validatePhoneNumber(s.toString())
            }
        })
        
        // Cancel button
        binding.btnCancel.setOnClickListener {
            soundManager.playKeyClickSound()
            onCancelClick?.invoke()
            dismiss()
        }
        
        // Add button
        binding.btnAdd.setOnClickListener {
            soundManager.playKeyClickSound()
            val phoneNumber = binding.etPhoneNumber.text.toString().trim()
            
            if (phoneNumber.isEmpty()) {
                Toast.makeText(activity, "Please enter phone number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            // Validate phone number
            if (!phoneNumber.matches(Regex("^[+]?[0-9\\s\\-\\(\\)]{3,20}$"))) {
                Toast.makeText(activity, "Invalid phone number format", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            // Show confirmation dialog trước khi add
            showConfirmBlockDialogForPhoneNumber(phoneNumber)
        }
        
        // From contacts button
        binding.btnFromContacts.setOnClickListener {
            soundManager.playKeyClickSound()
            showContactPicker()
        }
        
        // From call log button
        binding.btnFromCallLog.setOnClickListener {
            soundManager.playKeyClickSound()
            showCallLogPicker()
        }
        
        // Focus on input field and show keyboard
        binding.etPhoneNumber.requestFocus()
        binding.etPhoneNumber.postDelayed({
            val imm = activity.getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
            imm.showSoftInput(binding.etPhoneNumber, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
        }, 100)
    }
    
    private fun validatePhoneNumber(phoneNumber: String) {
        val isValid = phoneNumber.isEmpty() || phoneNumber.matches(Regex("^[+]?[0-9\\s\\-\\(\\)]{3,20}$"))
        binding.tilPhoneNumber.error = if (isValid) null else "Invalid phone number"
    }
    
    /**
     * Hiển thị Bottom Sheet chọn contact
     */
    private fun showContactPicker() {
        // Check permission
        if (!hasContactsPermission()) {
            Toast.makeText(activity, "Contacts permission is required", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Load contacts in background - sử dụng cache để tăng hiệu năng
        activity.lifecycleScope.launch {
            try {
                val contacts = withContext(Dispatchers.IO) {
                    // Sử dụng ContactCache để load contacts (bao gồm cả system và SIM contacts)
                    contactCache.getAllContacts()
                }
                
                if (contacts.isEmpty()) {
                    Toast.makeText(activity, "No contacts found", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                
                // Show bottom sheet with contacts
                val bottomSheet = BlockContactPickerBottomSheet(
                    contacts = contacts,
                    onContactSelected = { contact ->
                        // Điền số điện thoại vào input field
                        binding.etPhoneNumber.setText(contact.phoneNumber)
                    }
                )
                
                bottomSheet.show(activity.supportFragmentManager, BlockContactPickerBottomSheet.TAG)
                
            } catch (e: Exception) {
                Toast.makeText(activity, "Error loading contacts: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    /**
     * Hiển thị Bottom Sheet chọn call log
     */
    private fun showCallLogPicker() {
        // Check permission
        if (!hasCallLogPermission()) {
            Toast.makeText(activity, "Call log permission is required", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Load call logs in background
        activity.lifecycleScope.launch {
            try {
                val callLogs = withContext(Dispatchers.IO) {
                    recentsHelper.getCallLogs(limit = 100)
                }
                
                if (callLogs.isEmpty()) {
                    Toast.makeText(activity, "No call logs found", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                
                // Show bottom sheet with call logs
                val bottomSheet = CallLogPickerBottomSheet(
                    callLogs = callLogs,
                    onCallLogSelected = { callLog ->
                        // Điền số điện thoại vào input field
                        binding.etPhoneNumber.setText(callLog.phoneNumber)
                    }
                )
                
                bottomSheet.show(activity.supportFragmentManager, CallLogPickerBottomSheet.TAG)
                
            } catch (e: Exception) {
                Toast.makeText(activity, "Error loading call logs: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    /**
     * Hiển thị dialog xác nhận block cho phone number
     */
    private fun showConfirmBlockDialogForPhoneNumber(phoneNumber: String) {
        // Load contact info từ phone number (nếu có)
        activity.lifecycleScope.launch {
            try {
                val contacts = withContext(Dispatchers.IO) {
                    contactCache.getAllContacts()
                }
                
                // Tìm contact theo phone number
                val matchedContact = contacts.find { it.phoneNumber == phoneNumber }
                
                val contact = if (matchedContact != null) {
                    // Sử dụng thông tin contact có sẵn
                    matchedContact
                } else {
                    // Tạo contact object mới với phone number
                    Contact(
                        id = 0L,
                        displayName = phoneNumber,
                        phoneNumber = phoneNumber,
                        photoUri = null,
                        simId = 0,
                        simName = "",
                        email = null,
                        isFavorite = false,
                        note = null,
                        isEmergency = false,
                        isBlocked = false
                    )
                }
                
                // Show confirmation dialog
                val confirmDialog = ConfirmBlockContactDialog(
                    context = activity,
                    contact = contact,
                    onConfirmBlock = { confirmedContact ->
                        // Add phone number to blocked list
                        onNumberAdded(confirmedContact.phoneNumber)
                        dismiss()
                    }
                )
                confirmDialog.show()
                
            } catch (e: Exception) {
                Toast.makeText(activity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    /**
     * Kiểm tra quyền truy cập contacts
     */
    private fun hasContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            activity,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Kiểm tra quyền truy cập call log
     */
    private fun hasCallLogPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            activity,
            Manifest.permission.READ_CALL_LOG
        ) == PackageManager.PERMISSION_GRANTED
    }
}
