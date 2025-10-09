package com.example.mycall.fake

import android.Manifest
import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.View
import android.view.Window
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import com.example.mycall.R
import com.example.mycall.data.contact.Contact
import com.example.mycall.data.contact.ContactHelper
import com.example.mycall.utils.AvatarHelper
import com.example.mycall.utils.SoundManager
import com.example.mycall.utils.VibrationManager
import java.io.IOException

/**
 * Activity để thiết lập và bắt đầu cuộc gọi giả định
 */
class FakeCallActivity : AppCompatActivity() {
    
    private lateinit var fakeCallManager: FakeCallManager
    private lateinit var contactHelper: ContactHelper
    private lateinit var avatarHelper: AvatarHelper
    private lateinit var soundManager: SoundManager
    private lateinit var vibrationManager: VibrationManager
    
    private var selectedContact: Contact? = null
    private var selectedCallType: FakeCallType = FakeCallType.INCOMING
    private var countdownSeconds = 5
    private var selectedAvatarUri: Uri? = null
    private var selectedAvatarBitmap: Bitmap? = null
    private var currentAvatarPreview: ImageView? = null
    
    // UI Components
    private lateinit var cardContactSelection: CardView
    private lateinit var spinnerCallType: Spinner
    private lateinit var editTextCountdown: EditText
    private lateinit var buttonStart: Button
    private lateinit var buttonBack: Button
    private lateinit var buttonHeaderBack: ImageView
    
    // Phone Number Display Card
    private lateinit var cardPhoneNumberDisplay: CardView
    private lateinit var imageSelectedContactAvatar: ImageView
    private lateinit var textSelectedContactName: TextView
    private lateinit var textSelectedPhoneNumber: TextView
    
    private var contactList = mutableListOf<Contact>()
    
    // Activity result launcher for image picker
    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                handleSelectedImage(uri)
            }
        }
    }
    
    companion object {
        private const val TAG = "FakeCallActivity"
        private const val REQUEST_PERMISSION_READ_MEDIA_IMAGES = 1001
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fake_call)
        
        initViews()
        initManagers()
        setupClickListeners()
        loadContacts()
        setupSpinners()
    }
    
    private fun initViews() {
        cardContactSelection = findViewById(R.id.card_contact_selection)
        spinnerCallType = findViewById(R.id.spinner_call_type)
        editTextCountdown = findViewById(R.id.edit_text_countdown)
        buttonStart = findViewById(R.id.button_start_fake_call)
        buttonBack = findViewById(R.id.button_back)
        buttonHeaderBack = findViewById(R.id.button_header_back)
        
        // Phone Number Display Card
        cardPhoneNumberDisplay = findViewById(R.id.card_phone_number_display)
        imageSelectedContactAvatar = findViewById(R.id.image_selected_contact_avatar)
        textSelectedContactName = findViewById(R.id.text_selected_contact_name)
        textSelectedPhoneNumber = findViewById(R.id.text_selected_phone_number)
    }
    
    private fun initManagers() {
        fakeCallManager = FakeCallManager(this)
        contactHelper = ContactHelper(this)
        avatarHelper = AvatarHelper(this)
        soundManager = SoundManager.getInstance(this)
        vibrationManager = VibrationManager.getInstance(this)
    }
    
    private fun setupClickListeners() {
        // Click vào card để chọn contact
        cardContactSelection.setOnClickListener {
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
            showContactMethodDialog()
        }
        
        buttonStart.setOnClickListener {
            startFakeCall()
        }
        
        buttonBack.setOnClickListener {
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
            finish()
        }
        
        buttonHeaderBack.setOnClickListener {
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
            finish()
        }
    }
    
    private fun loadContacts() {
        try {
            contactList.clear()
            contactList.addAll(contactHelper.getAllContacts())
            Log.d(TAG, "Loaded ${contactList.size} contacts")
        } catch (e: Exception) {
            Log.e(TAG, "Error loading contacts", e)
            Toast.makeText(this, "Error loading contacts", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun setupSpinners() {
        // Setup call type spinner
        val callTypes = arrayOf("Incoming Call", "Outgoing Call")
        val callTypeAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, callTypes)
        callTypeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCallType.adapter = callTypeAdapter
        
        spinnerCallType.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedCallType = if (position == 0) FakeCallType.INCOMING else FakeCallType.OUTGOING
            }
            
            override fun onNothingSelected(parent: AdapterView<*>?) {
                selectedCallType = FakeCallType.INCOMING
            }
        }
        
        // Set default countdown
        editTextCountdown.setText("5")
    }
    
    /**
     * Hiển thị dialog chọn phương thức nhập contact
     */
    private fun showContactMethodDialog() {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_contact_method_selection)
        
        // Set dialog width và background
        dialog.window?.apply {
            setLayout(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setBackgroundDrawableResource(android.R.color.transparent)
            // Add margin to the dialog
            val layoutParams = attributes
            layoutParams.width = (resources.displayMetrics.widthPixels * 0.9).toInt()
            attributes = layoutParams
        }
        
        val cardManualInput = dialog.findViewById<CardView>(R.id.card_manual_input)
        val cardChooseContact = dialog.findViewById<CardView>(R.id.card_choose_contact)
        
        cardManualInput.setOnClickListener {
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
            dialog.dismiss()
            showManualInputDialog()
        }
        
        cardChooseContact.setOnClickListener {
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
            dialog.dismiss()
            showContactPickerDialog()
        }
        
        dialog.show()
    }
    
    /**
     * Hiển thị dialog nhập thông tin thủ công
     */
    private fun showManualInputDialog() {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_manual_phone_input)
        
        // Set dialog width và background
        dialog.window?.apply {
            setLayout(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setBackgroundDrawableResource(android.R.color.transparent)
            // Add margin to the dialog
            val layoutParams = attributes
            layoutParams.width = (resources.displayMetrics.widthPixels * 0.9).toInt()
            attributes = layoutParams
        }
        
        val imageAvatarPreview = dialog.findViewById<ImageView>(R.id.image_avatar_preview)
        val buttonSelectAvatar = dialog.findViewById<Button>(R.id.button_select_avatar)
        val editTextName = dialog.findViewById<EditText>(R.id.edit_text_name)
        val editTextPhone = dialog.findViewById<EditText>(R.id.edit_text_phone)
        val buttonCancel = dialog.findViewById<Button>(R.id.button_cancel_manual)
        val buttonConfirm = dialog.findViewById<Button>(R.id.button_confirm_manual)
        
        // Reset avatar
        selectedAvatarUri = null
        selectedAvatarBitmap = null
        currentAvatarPreview = imageAvatarPreview
        
        buttonSelectAvatar.setOnClickListener {
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
            checkPermissionAndPickImage()
        }
        
        buttonCancel.setOnClickListener {
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
            currentAvatarPreview = null
            dialog.dismiss()
        }
        
        buttonConfirm.setOnClickListener {
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
            
            val name = editTextName.text.toString().trim()
            val phone = editTextPhone.text.toString().trim()
            
            if (name.isEmpty()) {
                Toast.makeText(this, "Please enter contact name", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            if (phone.isEmpty()) {
                Toast.makeText(this, "Please enter phone number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            // Tạo contact giả với thông tin đã nhập
            selectedContact = Contact(
                    id = -1L,
                displayName = name,
                phoneNumber = phone,
                simId = 0,
                simName = "Fake Call",
                photoUri = selectedAvatarUri?.toString()
            )
            
            updateContactInfo()
            currentAvatarPreview = null
            dialog.dismiss()
        }
        
        dialog.show()
    }
    
    /**
     * Hiển thị dialog chọn contact từ danh bạ
     */
    private fun showContactPickerDialog() {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_contact_picker)
        
        // Set dialog width và background
        dialog.window?.apply {
            setLayout(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setBackgroundDrawableResource(android.R.color.transparent)
            // Add margin to the dialog
            val layoutParams = attributes
            layoutParams.width = (resources.displayMetrics.widthPixels * 0.9).toInt()
            attributes = layoutParams
        }
        
        val spinnerContacts = dialog.findViewById<Spinner>(R.id.spinner_dialog_contacts)
        val buttonCancel = dialog.findViewById<Button>(R.id.button_cancel_picker)
        val buttonConfirm = dialog.findViewById<Button>(R.id.button_confirm_picker)
        
        // Setup spinner
        val adapter = ContactSpinnerAdapter(this, contactList)
        spinnerContacts.adapter = adapter
        
        var tempSelectedContact: Contact? = null
        
        spinnerContacts.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position > 0) {
                    tempSelectedContact = contactList[position - 1]
                } else {
                    tempSelectedContact = null
                }
            }
            
            override fun onNothingSelected(parent: AdapterView<*>?) {
                tempSelectedContact = null
            }
        }
        
        buttonCancel.setOnClickListener {
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
            dialog.dismiss()
        }
        
        buttonConfirm.setOnClickListener {
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
            
            if (tempSelectedContact == null) {
                Toast.makeText(this, "Please select a contact", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            selectedContact = tempSelectedContact
            selectedAvatarUri = null
            selectedAvatarBitmap = null
            updateContactInfo()
            dialog.dismiss()
        }
        
        dialog.show()
    }
    
    /**
     * Kiểm tra quyền và mở image picker
     */
    private fun checkPermissionAndPickImage() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            // Android 13+ sử dụng READ_MEDIA_IMAGES
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                == PackageManager.PERMISSION_GRANTED) {
                openImagePicker()
            } else {
                requestPermissions(
                    arrayOf(Manifest.permission.READ_MEDIA_IMAGES),
                    REQUEST_PERMISSION_READ_MEDIA_IMAGES
                )
            }
        } else {
            // Android 12 và thấp hơn sử dụng READ_EXTERNAL_STORAGE
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED) {
                openImagePicker()
            } else {
                requestPermissions(
                    arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
                    REQUEST_PERMISSION_READ_MEDIA_IMAGES
                )
            }
        }
    }
    
    /**
     * Mở image picker
     */
    private fun openImagePicker() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        imagePickerLauncher.launch(intent)
    }
    
    /**
     * Xử lý ảnh được chọn
     */
    private fun handleSelectedImage(uri: Uri) {
        try {
            selectedAvatarUri = uri
            selectedAvatarBitmap = MediaStore.Images.Media.getBitmap(contentResolver, uri)
            
            // Cập nhật preview trong dialog nếu có
            currentAvatarPreview?.setImageBitmap(selectedAvatarBitmap)
            
            Toast.makeText(this, "Avatar selected successfully", Toast.LENGTH_SHORT).show()
        } catch (e: IOException) {
            Log.e(TAG, "Error loading image", e)
            Toast.makeText(this, "Error loading image", Toast.LENGTH_SHORT).show()
        }
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            REQUEST_PERMISSION_READ_MEDIA_IMAGES -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    openImagePicker()
                } else {
                    Toast.makeText(this, "Permission denied to read images", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    /**
     * Cập nhật hiển thị thông tin contact
     */
    private fun updateContactInfo() {
        selectedContact?.let { contact ->
            // Show and update Phone Number Display Card
            cardPhoneNumberDisplay.visibility = View.VISIBLE
            textSelectedContactName.text = contact.displayName
            textSelectedPhoneNumber.text = contact.phoneNumber
            
            // Setup avatar
            if (selectedAvatarBitmap != null) {
                // Sử dụng ảnh tùy chỉnh
                imageSelectedContactAvatar.setImageBitmap(selectedAvatarBitmap)
            } else {
                // Sử dụng avatar từ contact
                avatarHelper.setupAvatar(imageSelectedContactAvatar, contact.displayName, contact.photoUri)
            }
        }
    }
    
    private fun startFakeCall() {
        // Validate input
        if (selectedContact == null) {
            Toast.makeText(this, "Please select a contact", Toast.LENGTH_SHORT).show()
            return
        }
        
        val countdownText = editTextCountdown.text.toString().trim()
        if (countdownText.isEmpty()) {
            Toast.makeText(this, "Please enter countdown seconds", Toast.LENGTH_SHORT).show()
            return
        }
        
        val countdown = countdownText.toIntOrNull()
        if (countdown == null || countdown < 1 || countdown > 60) {
            Toast.makeText(this, "Countdown must be between 1-60 seconds", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Play sound and vibrate
        soundManager.playKeyClickSound()
        vibrationManager.vibrateButtonClick()
        
        // Start fake call
        fakeCallManager.startFakeCall(selectedContact!!, countdown, selectedCallType)
        
        // Show confirmation
        val callTypeText = if (selectedCallType == FakeCallType.INCOMING) "incoming" else "outgoing"
        Toast.makeText(this, 
            "Fake $callTypeText call will start in $countdown seconds", 
            Toast.LENGTH_LONG).show()
        
        // Finish activity
        finish()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        fakeCallManager.cleanup()
    }
}
