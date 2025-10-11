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
import com.example.mycall.data.contact.ContactHelper
import com.example.mycall.databinding.DialogAddNumberBinding
import com.example.mycall.utils.SoundManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Dialog thêm số vào danh sách chặn với iOS-like design
 */
class AddNumberDialog(
    context: Context,
    private val onNumberAdded: (String) -> Unit,
    private val onCancelClick: (() -> Unit)? = null
) : Dialog(context) {
    
    private lateinit var binding: DialogAddNumberBinding
    private lateinit var soundManager: SoundManager
    private lateinit var contactHelper: ContactHelper
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Remove default dialog styling
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        
        // Inflate custom layout
        binding = DialogAddNumberBinding.inflate(LayoutInflater.from(context))
        setContentView(binding.root)
        
        // Initialize helpers
        soundManager = SoundManager.getInstance(context)
        contactHelper = ContactHelper(context)
        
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
                Toast.makeText(context, "Please enter phone number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            // Validate phone number
            if (!phoneNumber.matches(Regex("^[+]?[0-9\\s\\-\\(\\)]{3,20}$"))) {
                Toast.makeText(context, "Invalid phone number format", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            onNumberAdded(phoneNumber)
            dismiss()
        }
        
        // From contacts button
        binding.btnFromContacts.setOnClickListener {
            soundManager.playKeyClickSound()
            showContactPicker()
        }
        
        // From call log button
        binding.btnFromCallLog.setOnClickListener {
            soundManager.playKeyClickSound()
            Toast.makeText(context, "Select from call log - Coming soon", Toast.LENGTH_SHORT).show()
        }
        
        // Focus on input field and show keyboard
        binding.etPhoneNumber.requestFocus()
        binding.etPhoneNumber.postDelayed({
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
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
            Toast.makeText(context, "Contacts permission is required", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Check if context is AppCompatActivity
        val activity = context as? AppCompatActivity
        if (activity == null) {
            Toast.makeText(context, "Unable to show contact picker", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Load contacts in background
        activity.lifecycleScope.launch {
            try {
                val contacts = withContext(Dispatchers.IO) {
                    contactHelper.getAllContactsOptimized()
                }
                
                if (contacts.isEmpty()) {
                    Toast.makeText(context, "No contacts found", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                
                // Show bottom sheet with contacts
                val bottomSheet = BlockContactPickerBottomSheet(
                    contacts = contacts,
                    onContactSelected = { contact ->
                        // Show confirmation dialog
                        showConfirmBlockDialog(contact)
                    }
                )
                
                bottomSheet.show(activity.supportFragmentManager, BlockContactPickerBottomSheet.TAG)
                
            } catch (e: Exception) {
                Toast.makeText(context, "Error loading contacts: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    /**
     * Hiển thị dialog xác nhận block contact
     */
    private fun showConfirmBlockDialog(contact: Contact) {
        val confirmDialog = ConfirmBlockContactDialog(
            context = context,
            contact = contact,
            onConfirmBlock = { confirmedContact ->
                // Add phone number to blocked list
                onNumberAdded(confirmedContact.phoneNumber)
                dismiss()
            }
        )
        confirmDialog.show()
    }
    
    /**
     * Kiểm tra quyền truy cập contacts
     */
    private fun hasContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }
}
