package com.example.mycall.ui.contact

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.ContactsContract
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.mycall.R
import com.example.mycall.data.contact.Contact
import com.example.mycall.data.contact.ContactHelper
import com.example.mycall.data.sim.SIMAccount
import com.example.mycall.data.sim.SIMHelper
import com.example.mycall.ui.contacts.SIMSelectionDialog

class AddContactActivity : AppCompatActivity() {
    
    private lateinit var editTextName: EditText
    private lateinit var editTextPhone: EditText
    private lateinit var editTextEmail: EditText
    private lateinit var buttonBack: ImageView
    private lateinit var buttonCancel: Button
    private lateinit var buttonSave: Button
    
    private lateinit var contactHelper: ContactHelper
    private lateinit var simHelper: SIMHelper
    private var availableSIMs = listOf<SIMAccount>()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Enable edge-to-edge display
        WindowCompat.setDecorFitsSystemWindows(window, false)
        
        setContentView(R.layout.activity_add_contact)
        
        // Setup system window insets handling
        setupSystemWindowInsets()
        
        initViews()
        initHelpers()
        setupClickListeners()
        loadSIMData()
        
        // Nhận số điện thoại từ intent nếu có
        val phoneNumber = intent.getStringExtra(EXTRA_PHONE_NUMBER)
        phoneNumber?.let {
            editTextPhone.setText(it)
        }
    }
    
    private fun initViews() {
        editTextName = findViewById(R.id.edit_text_name)
        editTextPhone = findViewById(R.id.edit_text_phone)
        editTextEmail = findViewById(R.id.edit_text_email)
        buttonBack = findViewById(R.id.btn_back)
        buttonCancel = findViewById(R.id.btn_cancel)
        buttonSave = findViewById(R.id.btn_save)
    }
    
    private fun initHelpers() {
        contactHelper = ContactHelper(this)
        simHelper = SIMHelper(this)
    }
    
    private fun setupClickListeners() {
        buttonBack.setOnClickListener {
            finish()
        }
        
        buttonCancel.setOnClickListener {
            finish()
        }
        
        buttonSave.setOnClickListener {
            saveContact()
        }
    }
    
    private fun loadSIMData() {
        if (checkPermissions()) {
            availableSIMs = simHelper.getAvailableSIMCards()
        } else {
            requestPermissions()
        }
    }
    
    private fun saveContact() {
        val name = editTextName.text.toString().trim()
        val phone = editTextPhone.text.toString().trim()
        val email = editTextEmail.text.toString().trim()
        
        // Validate input
        if (name.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập tên liên lạc", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (phone.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập số điện thoại", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (!isValidPhoneNumber(phone)) {
            Toast.makeText(this, "Số điện thoại không hợp lệ", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Show SIM selection dialog
        showSIMSelectionDialog(name, phone, email)
    }
    
    private fun showSIMSelectionDialog(name: String, phone: String, email: String) {
        if (availableSIMs.isEmpty()) {
            Toast.makeText(this, "Không có SIM nào khả dụng", Toast.LENGTH_SHORT).show()
            return
        }
        
        val dialog = SIMSelectionDialog(availableSIMs) { selectedSIM ->
            saveContactToSIM(name, phone, email, selectedSIM)
        }
        dialog.show(supportFragmentManager, "sim_selection")
    }
    
    private fun saveContactToSIM(name: String, phone: String, email: String, simAccount: SIMAccount) {
        if (checkContactPermissions()) {
            try {
                val contact = Contact(
                    id = -1, // Sẽ được tạo mới
                    displayName = name,
                    phoneNumber = phone,
                    simId = simAccount.subscriptionId,
                    simName = simAccount.displayName,
                    email = if (email.isNotEmpty()) email else null,
                    isFavorite = false
                )
                
                val success = contactHelper.saveContactToSIM(contact, simAccount.subscriptionId)
                
                if (success) {
                    Toast.makeText(this, "Đã lưu liên lạc vào ${simAccount.displayName}", Toast.LENGTH_SHORT).show()
                    
                    // Sync với hệ thống contacts của Android
                    syncWithAndroidContacts(name, phone, email)
                    
                    // Trả về kết quả thành công
                    val resultIntent = Intent()
                    resultIntent.putExtra(EXTRA_CONTACT_SAVED, true)
                    resultIntent.putExtra(EXTRA_CONTACT_NAME, name)
                    resultIntent.putExtra(EXTRA_CONTACT_PHONE, phone)
                    setResult(RESULT_OK, resultIntent)
                    finish()
                } else {
                    Toast.makeText(this, "Lỗi khi lưu liên lạc", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("AddContactActivity", "Error saving contact", e)
                Toast.makeText(this, "Lỗi khi lưu liên lạc: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        } else {
            requestContactPermissions()
        }
    }
    
    private fun syncWithAndroidContacts(name: String, phone: String, email: String) {
        try {
            val intent = Intent(ContactsContract.Intents.Insert.ACTION)
            intent.type = ContactsContract.RawContacts.CONTENT_TYPE
            
            intent.putExtra(ContactsContract.Intents.Insert.NAME, name)
            intent.putExtra(ContactsContract.Intents.Insert.PHONE, phone)
            if (email.isNotEmpty()) {
                intent.putExtra(ContactsContract.Intents.Insert.EMAIL, email)
            }
            
            startActivity(intent)
        } catch (e: Exception) {
            Log.e("AddContactActivity", "Error syncing with Android contacts", e)
        }
    }
    
    private fun isValidPhoneNumber(phone: String): Boolean {
        // Kiểm tra số điện thoại có hợp lệ không
        val cleanPhone = phone.replace(Regex("[^0-9+]"), "")
        return cleanPhone.length >= 7 && cleanPhone.length <= 15
    }
    
    private fun checkPermissions(): Boolean {
        return ActivityCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    private fun checkContactPermissions(): Boolean {
        return ActivityCompat.checkSelfPermission(
            this,
            Manifest.permission.WRITE_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    private fun requestPermissions() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.READ_PHONE_STATE),
            REQUEST_PERMISSIONS
        )
    }
    
    private fun requestContactPermissions() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.WRITE_CONTACTS),
            REQUEST_CONTACT_PERMISSIONS
        )
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            REQUEST_PERMISSIONS -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    loadSIMData()
                } else {
                    Toast.makeText(this, "Cần quyền truy cập thông tin SIM", Toast.LENGTH_LONG).show()
                }
            }
            REQUEST_CONTACT_PERMISSIONS -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    // Permission granted, user can save contact now
                } else {
                    Toast.makeText(this, "Cần quyền ghi danh bạ", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    
    private fun setupSystemWindowInsets() {
        val rootView = findViewById<android.view.ViewGroup>(android.R.id.content)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { view, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(insets.left, insets.top, insets.right, insets.bottom)
            windowInsets
        }
    }
    
    companion object {
        const val EXTRA_PHONE_NUMBER = "phone_number"
        const val EXTRA_CONTACT_SAVED = "contact_saved"
        const val EXTRA_CONTACT_NAME = "contact_name"
        const val EXTRA_CONTACT_PHONE = "contact_phone"
        
        private const val REQUEST_PERMISSIONS = 1001
        private const val REQUEST_CONTACT_PERMISSIONS = 1002
    }
}
