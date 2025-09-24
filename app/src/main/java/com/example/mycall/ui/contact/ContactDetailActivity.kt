package com.example.mycall.ui.contact

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.mycall.R
import com.example.mycall.data.contact.Contact
import com.example.mycall.data.sim.SIMHelper

class ContactDetailActivity : AppCompatActivity() {

    private lateinit var contact: Contact
    private lateinit var simHelper: SIMHelper
    
    // UI Components
    private lateinit var buttonBack: ImageView
    private lateinit var buttonEdit: Button
    private lateinit var imageContactAvatar: ImageView
    private lateinit var textContactName: TextView
    private lateinit var textPhoneNumber: TextView
    private lateinit var editTextNote: EditText
    
    // Action components
    private lateinit var actionSendMessage: LinearLayout
    private lateinit var actionShareContact: LinearLayout
    private lateinit var actionAddFavorite: LinearLayout
    private lateinit var actionAddEmergency: LinearLayout
    private lateinit var actionBlockCaller: LinearLayout
    private lateinit var textFavoriteAction: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Enable edge-to-edge display
        WindowCompat.setDecorFitsSystemWindows(window, false)
        
        setContentView(R.layout.activity_contact_detail)
        
        // Setup system window insets handling
        setupSystemWindowInsets()
        
        simHelper = SIMHelper(this)
        
        // Get contact data from intent
        val contactName = intent.getStringExtra(EXTRA_CONTACT_NAME)
        val contactPhone = intent.getStringExtra(EXTRA_CONTACT_PHONE)
        val contactSimId = intent.getIntExtra(EXTRA_CONTACT_SIM_ID, -1)
        val contactSimName = intent.getStringExtra(EXTRA_CONTACT_SIM_NAME) ?: ""
        val contactEmail = intent.getStringExtra(EXTRA_CONTACT_EMAIL)
        val contactFavorite = intent.getBooleanExtra(EXTRA_CONTACT_FAVORITE, false)
        
        if (contactName == null || contactPhone == null) {
            Toast.makeText(this, "Không tìm thấy thông tin liên hệ", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        
        contact = Contact(
            id = 0, // We don't have the actual ID
            displayName = contactName,
            phoneNumber = contactPhone,
            simId = contactSimId,
            simName = contactSimName,
            email = contactEmail,
            isFavorite = contactFavorite,
            note = intent.getStringExtra(EXTRA_CONTACT_NOTE),
            isEmergency = intent.getBooleanExtra(EXTRA_CONTACT_EMERGENCY, false),
            isBlocked = intent.getBooleanExtra(EXTRA_CONTACT_BLOCKED, false)
        )
        
        initViews()
        setupClickListeners()
        displayContactInfo()
    }
    
    private fun initViews() {
        buttonBack = findViewById(R.id.button_back)
        buttonEdit = findViewById(R.id.button_edit)
        imageContactAvatar = findViewById(R.id.image_contact_avatar)
        textContactName = findViewById(R.id.text_contact_name)
        textPhoneNumber = findViewById(R.id.text_phone_number)
        editTextNote = findViewById(R.id.edit_text_note)
        
        // Action components
        actionSendMessage = findViewById(R.id.action_send_message)
        actionShareContact = findViewById(R.id.action_share_contact)
        actionAddFavorite = findViewById(R.id.action_add_favorite)
        actionAddEmergency = findViewById(R.id.action_add_emergency)
        actionBlockCaller = findViewById(R.id.action_block_caller)
        textFavoriteAction = findViewById(R.id.text_favorite_action)
    }
    
    private fun setupClickListeners() {
        buttonBack.setOnClickListener {
            // Trở về trang trước đó
            onBackPressed()
        }
        
        buttonEdit.setOnClickListener {
            // TODO: Implement edit contact functionality
            Toast.makeText(this, "Chức năng chỉnh sửa sẽ được thêm sau", Toast.LENGTH_SHORT).show()
        }
        
        // Action buttons
        findViewById<LinearLayout>(R.id.layout_action_buttons).let { actionLayout ->
            // Message button
            actionLayout.getChildAt(0).setOnClickListener {
                sendMessage()
            }
            
            // Call button
            actionLayout.getChildAt(1).setOnClickListener {
                makeCall()
            }
            
            // Video button
            actionLayout.getChildAt(2).setOnClickListener {
                makeVideoCall()
            }
            
            // Mail button
            actionLayout.getChildAt(3).setOnClickListener {
                sendEmail()
            }
            
            // Pay button
            actionLayout.getChildAt(4).setOnClickListener {
                // TODO: Implement payment functionality
                Toast.makeText(this, "Chức năng thanh toán sẽ được thêm sau", Toast.LENGTH_SHORT).show()
            }
        }
        
        textPhoneNumber.setOnClickListener {
            makeCall()
        }
        
        // Action listeners
        actionSendMessage.setOnClickListener {
            sendMessage()
        }
        
        actionShareContact.setOnClickListener {
            shareContact()
        }
        
        actionAddFavorite.setOnClickListener {
            toggleFavorite()
        }
        
        actionAddEmergency.setOnClickListener {
            toggleEmergency()
        }
        
        actionBlockCaller.setOnClickListener {
            toggleBlock()
        }
        
        // Add text watcher for note
        editTextNote.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                // Auto-save note when user types
                saveContactNote()
            }
        })
    }
    
    private fun displayContactInfo() {
        textContactName.text = contact.displayName
        textPhoneNumber.text = contact.phoneNumber
        
        // Set avatar with initials if no photo
        setAvatarWithInitials(contact.displayName)
        
        // Set note if available
        editTextNote.setText(contact.note ?: "")
        
        // Update action text based on current state
        updateActionTexts()
    }
    
    private fun setAvatarWithInitials(name: String) {
        // For now, we'll use a placeholder. Later you can add actual avatar logic
        // This would typically involve generating initials and setting them as text
        // or loading an actual contact photo
        imageContactAvatar.setImageResource(R.drawable.ic_person)
    }
    
    private fun makeCall() {
        if (checkCallPermission()) {
            val intent = Intent(Intent.ACTION_CALL)
            intent.data = Uri.parse("tel:${contact.phoneNumber}")
            
            // Add SIM information to intent if available
            if (contact.simId != -1) {
                intent.putExtra("android.telecom.extra.PHONE_ACCOUNT_HANDLE", contact.simId)
            }
            
            startActivity(intent)
            
            // Save SIM usage for this number
            if (contact.simId != -1) {
                val availableSIMs = simHelper.getAvailableSIMCards()
                val usedSIM = availableSIMs.find { it.subscriptionId == contact.simId }
                usedSIM?.let { sim ->
                    simHelper.saveCustomSIM(contact.phoneNumber, sim)
                }
            }
        } else {
            requestCallPermission()
        }
    }
    
    private fun makeVideoCall() {
        if (checkCallPermission()) {
            val intent = Intent(Intent.ACTION_CALL)
            intent.data = Uri.parse("tel:${contact.phoneNumber}")
            intent.putExtra("android.telecom.extra.START_CALL_WITH_VIDEO_STATE", 1)
            
            // Add SIM information to intent if available
            if (contact.simId != -1) {
                intent.putExtra("android.telecom.extra.PHONE_ACCOUNT_HANDLE", contact.simId)
            }
            
            startActivity(intent)
        } else {
            requestCallPermission()
        }
    }
    
    private fun sendMessage() {
        val intent = Intent(Intent.ACTION_SENDTO)
        intent.data = Uri.parse("sms:${contact.phoneNumber}")
        startActivity(intent)
    }
    
    private fun sendEmail() {
        // TODO: Implement email functionality if contact has email
        Toast.makeText(this, "Chức năng gửi email sẽ được thêm sau", Toast.LENGTH_SHORT).show()
    }
    
    private fun shareContact() {
        val shareIntent = Intent(Intent.ACTION_SEND)
        shareIntent.type = "text/plain"
        val shareText = "Liên hệ: ${contact.displayName}\nSố điện thoại: ${contact.phoneNumber}"
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText)
        startActivity(Intent.createChooser(shareIntent, "Chia sẻ liên hệ"))
    }
    
    private fun toggleFavorite() {
        contact = contact.copy(isFavorite = !contact.isFavorite)
        updateActionTexts()
        saveContactNote()
        Toast.makeText(this, 
            if (contact.isFavorite) "Đã thêm vào mục ưa thích" else "Đã bỏ khỏi mục ưa thích", 
            Toast.LENGTH_SHORT).show()
    }
    
    private fun toggleEmergency() {
        contact = contact.copy(isEmergency = !contact.isEmergency)
        Toast.makeText(this, 
            if (contact.isEmergency) "Đã thêm vào liên hệ khẩn cấp" else "Đã bỏ khỏi liên hệ khẩn cấp", 
            Toast.LENGTH_SHORT).show()
    }
    
    private fun toggleBlock() {
        contact = contact.copy(isBlocked = !contact.isBlocked)
        Toast.makeText(this, 
            if (contact.isBlocked) "Đã chặn người gọi" else "Đã bỏ chặn người gọi", 
            Toast.LENGTH_SHORT).show()
    }
    
    private fun updateActionTexts() {
        textFavoriteAction.text = if (contact.isFavorite) "Bỏ khỏi Mục ưa thích" else "Thêm vào Mục ưa thích"
    }
    
    private fun saveContactNote() {
        // TODO: Implement saving contact note to database or SharedPreferences
        // For now, just update the contact object
        val note = editTextNote.text.toString()
        contact = contact.copy(note = note)
        // Don't show toast for every keystroke, only show when user finishes editing
    }
    
    private fun checkCallPermission(): Boolean {
        return ActivityCompat.checkSelfPermission(
            this,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    private fun requestCallPermission() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.CALL_PHONE),
            REQUEST_CALL_PERMISSION
        )
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            REQUEST_CALL_PERMISSION -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    // Permission granted, user can make call now
                } else {
                    Toast.makeText(this, "Cần quyền gọi điện", Toast.LENGTH_LONG).show()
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
    
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        super.onBackPressed()
        // Activity sẽ tự động finish và trở về trang trước
    }
    
    companion object {
        const val EXTRA_CONTACT_NAME = "extra_contact_name"
        const val EXTRA_CONTACT_PHONE = "extra_contact_phone"
        const val EXTRA_CONTACT_SIM_ID = "extra_contact_sim_id"
        const val EXTRA_CONTACT_SIM_NAME = "extra_contact_sim_name"
        const val EXTRA_CONTACT_EMAIL = "extra_contact_email"
        const val EXTRA_CONTACT_FAVORITE = "extra_contact_favorite"
        const val EXTRA_CONTACT_NOTE = "extra_contact_note"
        const val EXTRA_CONTACT_EMERGENCY = "extra_contact_emergency"
        const val EXTRA_CONTACT_BLOCKED = "extra_contact_blocked"
        private const val REQUEST_CALL_PERMISSION = 1001
    }
}
