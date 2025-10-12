package com.example.mycall.fake

import android.Manifest
import android.app.Activity
import android.app.Dialog
import android.app.ProgressDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.CountDownTimer
import android.provider.MediaStore
import android.util.Log
import android.view.View
import android.view.Window
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.mycall.R
import com.example.mycall.data.contact.Contact
import com.example.mycall.data.contact.ContactHelper
import com.example.mycall.ui.call.CallActivity
import com.example.mycall.ui.call.IncomingCallActivity
import com.example.mycall.utils.AvatarHelper
import com.example.mycall.utils.SoundManager
import com.example.mycall.utils.VibrationManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    private var contactsLoaded = false
    private var loadingDialog: ProgressDialog? = null
    
    // Background selection
    private var selectedBackgroundUri: Uri? = null
    private var selectedBackgroundRes: Int? = null
    
    // UI Components
    private lateinit var cardContactSelection: CardView
    private lateinit var cardBackgroundSelection: CardView
    private lateinit var imageBackgroundPreview: ImageView
    private lateinit var cardCallType: CardView
    private lateinit var imageCallTypeIcon: ImageView
    private lateinit var textSelectedCallType: TextView
    private lateinit var editTextCountdown: EditText
    private lateinit var buttonStart: Button
    private lateinit var buttonBack: Button
    private lateinit var buttonHeaderBack: ImageView
    
    // Phone Number Display Card
    private lateinit var cardPhoneNumberDisplay: CardView
    private lateinit var imageSelectedContactAvatar: ImageView
    private lateinit var textSelectedContactName: TextView
    private lateinit var textSelectedPhoneNumber: TextView
    
    // Countdown Progress Card
    private lateinit var cardCountdownProgress: CardView
    private lateinit var textCountdownTimer: TextView
    private lateinit var textCountdownContact: TextView
    private lateinit var progressCountdown: android.widget.ProgressBar
    private lateinit var buttonCancelCountdown: Button
    
    // Settings Cards
    private lateinit var cardCountdownSettings: CardView
    
    private var contactList = mutableListOf<Contact>()
    private var localCountDownTimer: CountDownTimer? = null
    
    // Activity result launcher for avatar image picker
    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                handleSelectedImage(uri)
            }
        }
    }
    
    // Activity result launcher for background image picker
    private val backgroundPickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                handleSelectedBackground(uri)
            }
        }
    }
    
    companion object {
        private const val TAG = "FakeCallActivity"
        private const val REQUEST_PERMISSION_READ_MEDIA_IMAGES = 1001
        private const val REQUEST_PERMISSION_READ_MEDIA_IMAGES_BG = 1002
        private const val REQUEST_PERMISSION_READ_CONTACTS = 1003
        
        // Keys for SharedPreferences
        private const val PREF_SELECTED_BACKGROUND = "selected_background"
        private const val PREF_BACKGROUND_TYPE = "background_type"
        private const val PREF_BACKGROUND_URI = "background_uri"
        private const val PREF_BACKGROUND_RES = "background_res"
        
        const val TYPE_URI = "uri"
        const val TYPE_RESOURCE = "resource"
        
        // Extra keys for passing background to call activities
        const val EXTRA_BACKGROUND_TYPE = "background_type"
        const val EXTRA_BACKGROUND_URI = "background_uri"
        const val EXTRA_BACKGROUND_RES = "background_res"
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fake_call)
        
        initViews()
        initManagers()
        setupClickListeners()
        // Don't load contacts in onCreate - lazy load when needed
        setupDefaultValues()
    }
    
    private fun initViews() {
        cardContactSelection = findViewById(R.id.card_contact_selection)
        cardBackgroundSelection = findViewById(R.id.card_background_selection)
        imageBackgroundPreview = findViewById(R.id.image_background_preview)
        cardCallType = findViewById(R.id.card_call_type)
        imageCallTypeIcon = findViewById(R.id.image_call_type_icon)
        textSelectedCallType = findViewById(R.id.text_selected_call_type)
        editTextCountdown = findViewById(R.id.edit_text_countdown)
        buttonStart = findViewById(R.id.button_start_fake_call)
        buttonBack = findViewById(R.id.button_back)
        buttonHeaderBack = findViewById(R.id.button_header_back)
        
        // Phone Number Display Card
        cardPhoneNumberDisplay = findViewById(R.id.card_phone_number_display)
        imageSelectedContactAvatar = findViewById(R.id.image_selected_contact_avatar)
        textSelectedContactName = findViewById(R.id.text_selected_contact_name)
        textSelectedPhoneNumber = findViewById(R.id.text_selected_phone_number)
        
        // Countdown Progress Card
        cardCountdownProgress = findViewById(R.id.card_countdown_progress)
        textCountdownTimer = findViewById(R.id.text_countdown_timer)
        textCountdownContact = findViewById(R.id.text_countdown_contact)
        progressCountdown = findViewById(R.id.progress_countdown)
        buttonCancelCountdown = findViewById(R.id.button_cancel_countdown)
        
        // Settings Cards
        cardCountdownSettings = findViewById(R.id.card_countdown_settings)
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
        
        // Click vào card phone number display để chỉnh sửa contact
        cardPhoneNumberDisplay.setOnClickListener {
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
            showManualInputDialog(selectedContact)
        }
        
        // Click vào card để chọn background
        cardBackgroundSelection.setOnClickListener {
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
            showBackgroundMethodDialog()
        }
        
        // Click vào card để chọn call type
        cardCallType.setOnClickListener {
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
            showCallTypeSelectionDialog()
        }
        
        buttonStart.setOnClickListener {
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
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
        
        buttonCancelCountdown.setOnClickListener {
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
            cancelCountdown()
        }
    }
    
    /**
     * Load contacts trong background thread
     */
    private fun loadContactsAsync(onComplete: () -> Unit = {}) {
        if (contactsLoaded) {
            Log.d(TAG, "Contacts already loaded, count: ${contactList.size}")
            onComplete()
            return
        }
        
        Log.d(TAG, "Starting to load contacts...")
        
        // Show loading dialog
        loadingDialog = ProgressDialog(this).apply {
            setMessage("Loading contacts...")
            setCancelable(false)
            show()
        }
        
        lifecycleScope.launch {
            try {
                // Load all contacts from phone (Google, Local, SIM) using optimized method
                val contacts = withContext(Dispatchers.IO) {
                    Log.d(TAG, "Loading contacts in IO thread...")
                    contactHelper.getAllContactsOptimized()
                }
                
                // Update UI on main thread
                withContext(Dispatchers.Main) {
                    contactList.clear()
                    contactList.addAll(contacts)
                    contactsLoaded = true
                    Log.d(TAG, "Successfully loaded ${contactList.size} contacts")
                    
                    loadingDialog?.dismiss()
                    loadingDialog = null
                    
                    if (contactList.isEmpty()) {
                        Log.w(TAG, "No contacts found after loading")
                        Toast.makeText(
                            this@FakeCallActivity,
                            "No contacts found. Make sure you have contacts saved.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    
                    onComplete()
                }
            } catch (e: SecurityException) {
                withContext(Dispatchers.Main) {
                    Log.e(TAG, "SecurityException: Permission denied", e)
                    Toast.makeText(
                        this@FakeCallActivity,
                        "Permission denied. Please grant contacts permission.",
                        Toast.LENGTH_SHORT
                    ).show()
                    
                    loadingDialog?.dismiss()
                    loadingDialog = null
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Log.e(TAG, "Error loading contacts: ${e.message}", e)
                    Toast.makeText(
                        this@FakeCallActivity,
                        "Error loading contacts: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                    
                    loadingDialog?.dismiss()
                    loadingDialog = null
                }
            }
        }
    }
    
    private fun setupDefaultValues() {
        // Set default call type to Incoming
        selectedCallType = FakeCallType.INCOMING
        updateCallTypeUI()
        
        // Set default countdown
        editTextCountdown.setText("5")
    }
    
    /**
     * Hiển thị dialog chọn call type
     */
    private fun showCallTypeSelectionDialog() {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_call_type_selection)
        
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
        
        val cardIncomingCall = dialog.findViewById<CardView>(R.id.card_incoming_call)
        val cardOutgoingCall = dialog.findViewById<CardView>(R.id.card_outgoing_call)
        
        cardIncomingCall.setOnClickListener {
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
            selectedCallType = FakeCallType.INCOMING
            updateCallTypeUI()
            dialog.dismiss()
        }
        
        cardOutgoingCall.setOnClickListener {
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
            selectedCallType = FakeCallType.OUTGOING
            updateCallTypeUI()
            dialog.dismiss()
        }
        
        dialog.show()
    }
    
    /**
     * Cập nhật UI hiển thị call type đã chọn
     */
    private fun updateCallTypeUI() {
        when (selectedCallType) {
            FakeCallType.INCOMING -> {
                textSelectedCallType.text = "Incoming Call"
                imageCallTypeIcon.setImageResource(R.drawable.ic_call_incoming)
            }
            FakeCallType.OUTGOING -> {
                textSelectedCallType.text = "Outgoing Call"
                imageCallTypeIcon.setImageResource(R.drawable.ic_call_outgoing)
            }
        }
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
     * Validate phone number
     */
    private fun isValidPhoneNumber(phoneNumber: String): Boolean {
        if (phoneNumber.isBlank()) return false
        
        // Remove all spaces and dashes
        val cleanNumber = phoneNumber.replace(Regex("[\\s-]"), "")
        
        // Phone number must:
        // - Contain at least 3 digits
        // - Only contain digits, +, (, ), spaces, and dashes
        val phoneRegex = Regex("^\\+?[0-9()\\s-]{3,}$")
        if (!phoneRegex.matches(phoneNumber)) return false
        
        // Count digits (must have at least 3 digits)
        val digitCount = cleanNumber.count { it.isDigit() }
        return digitCount >= 3
    }
    
    /**
     * Hiển thị dialog nhập thông tin thủ công
     * @param existingContact Contact hiện tại để pre-fill và chỉnh sửa (nếu có)
     */
    private fun showManualInputDialog(existingContact: Contact? = null) {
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
        
        // Pre-fill thông tin nếu có existing contact (đang chỉnh sửa)
        if (existingContact != null) {
            editTextName.setText(existingContact.displayName)
            editTextPhone.setText(existingContact.phoneNumber)
            
            // Pre-fill avatar - ưu tiên avatar đã chọn, sau đó là avatar từ contact
            if (selectedAvatarBitmap != null) {
                imageAvatarPreview.setImageBitmap(selectedAvatarBitmap)
            } else if (existingContact.photoUri != null) {
                avatarHelper.setupAvatar(imageAvatarPreview, existingContact.displayName, existingContact.photoUri)
            }
            // Giữ nguyên selectedAvatarUri và selectedAvatarBitmap nếu đã có
        } else {
            // Reset avatar khi tạo contact mới
            selectedAvatarUri = null
            selectedAvatarBitmap = null
        }
        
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
            
            // Validate phone number
            if (!isValidPhoneNumber(phone)) {
                Toast.makeText(this, "Invalid phone number format. Please enter a valid phone number (min 3 digits)", Toast.LENGTH_SHORT).show()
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
        soundManager.playKeyClickSound()
        vibrationManager.vibrateButtonClick()
        
        // Kiểm tra quyền contacts trước
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED) {
            
            // Yêu cầu cấp quyền
            requestPermissions(
                arrayOf(Manifest.permission.READ_CONTACTS),
                REQUEST_PERMISSION_READ_CONTACTS
            )
            return
        }
        
        // Load contacts first if not loaded
        loadContactsAsync {
            showContactPickerBottomSheet()
        }
    }
    
    /**
     * Show BottomSheet to pick a contact
     */
    private fun showContactPickerBottomSheet() {
        // Kiểm tra activity state
        if (isFinishing || isDestroyed) {
            Log.w(TAG, "Activity is finishing or destroyed, cannot show bottom sheet")
            return
        }
        
        if (contactList.isEmpty()) {
            Toast.makeText(this, "No contacts available. Please check contacts permission.", Toast.LENGTH_SHORT).show()
            Log.w(TAG, "Contact list is empty")
            return
        }
        
        try {
            Log.d(TAG, "Showing contact picker with ${contactList.size} contacts")
            
            val bottomSheet = ContactPickerBottomSheet(contactList) { contact ->
                selectedContact = contact
                selectedAvatarUri = null
                selectedAvatarBitmap = null
                updateContactInfo()
                Toast.makeText(this, "Selected: ${contact.displayName}", Toast.LENGTH_SHORT).show()
            }
            
            bottomSheet.show(supportFragmentManager, ContactPickerBottomSheet.TAG)
            Log.d(TAG, "Contact picker bottom sheet shown successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error showing contact picker", e)
            Toast.makeText(this, "Error showing contacts: ${e.message}", Toast.LENGTH_SHORT).show()
        }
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
            REQUEST_PERMISSION_READ_MEDIA_IMAGES_BG -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    openBackgroundPicker()
                } else {
                    Toast.makeText(this, "Permission denied to read images", Toast.LENGTH_SHORT).show()
                }
            }
            REQUEST_PERMISSION_READ_CONTACTS -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    // Quyền được cấp, load contacts
                    loadContactsAsync {
                        showContactPickerBottomSheet()
                    }
                } else {
                    Toast.makeText(this, "Permission denied to read contacts", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    /**
     * Hiển thị dialog chọn phương thức chọn background
     */
    private fun showBackgroundMethodDialog() {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_background_method_selection)
        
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
        
        val cardChooseFromGallery = dialog.findViewById<CardView>(R.id.card_choose_from_gallery)
        val cardChoosePredefined = dialog.findViewById<CardView>(R.id.card_choose_predefined)
        
        cardChooseFromGallery.setOnClickListener {
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
            dialog.dismiss()
            checkPermissionAndPickBackground()
        }
        
        cardChoosePredefined.setOnClickListener {
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
            dialog.dismiss()
            showPredefinedBackgroundsDialog()
        }
        
        dialog.show()
    }
    
    /**
     * Kiểm tra quyền và mở background picker
     */
    private fun checkPermissionAndPickBackground() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            // Android 13+ sử dụng READ_MEDIA_IMAGES
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                == PackageManager.PERMISSION_GRANTED) {
                openBackgroundPicker()
            } else {
                requestPermissions(
                    arrayOf(Manifest.permission.READ_MEDIA_IMAGES),
                    REQUEST_PERMISSION_READ_MEDIA_IMAGES_BG
                )
            }
        } else {
            // Android 12 và thấp hơn sử dụng READ_EXTERNAL_STORAGE
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED) {
                openBackgroundPicker()
            } else {
                requestPermissions(
                    arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
                    REQUEST_PERMISSION_READ_MEDIA_IMAGES_BG
                )
            }
        }
    }
    
    /**
     * Mở background image picker
     */
    private fun openBackgroundPicker() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        backgroundPickerLauncher.launch(intent)
    }
    
    /**
     * Xử lý background được chọn từ gallery
     */
    private fun handleSelectedBackground(uri: Uri) {
        try {
            selectedBackgroundUri = uri
            selectedBackgroundRes = null
            
            // Save to SharedPreferences
            saveBackgroundPreference(TYPE_URI, uri.toString(), null)
            
            Toast.makeText(this, "Background selected successfully", Toast.LENGTH_SHORT).show()
            
            // Update UI preview if needed
            updateBackgroundPreview()
        } catch (e: IOException) {
            Log.e(TAG, "Error loading background image", e)
            Toast.makeText(this, "Error loading background image", Toast.LENGTH_SHORT).show()
        }
    }
    
    /**
     * Hiển thị dialog chọn background có sẵn
     */
    private fun showPredefinedBackgroundsDialog() {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_predefined_backgrounds)
        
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
        
        val recyclerBackgrounds = dialog.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.recycler_backgrounds)
        val buttonCancel = dialog.findViewById<Button>(R.id.button_cancel_background)
        val buttonConfirm = dialog.findViewById<Button>(R.id.button_confirm_background)
        
        // Setup RecyclerView with GridLayoutManager
        val backgroundsList = listOf(
            R.drawable.bg_call1,
            R.drawable.bg_call2,
            R.drawable.bg_call3,
            R.drawable.bg_call4,
            R.drawable.bg_call5,
            R.drawable.bg_call6,
            R.drawable.bg_call7,
            R.drawable.bg_call8,
            R.drawable.bg_call9,
            R.drawable.bg_call10,
            R.drawable.bg_call11,
            R.drawable.bg_call12,
            R.drawable.bg_call13
        )
        
        var tempSelectedBackground: Int? = null
        
        val adapter = BackgroundAdapter(backgroundsList) { selectedBg ->
            tempSelectedBackground = selectedBg
        }
        
        recyclerBackgrounds.layoutManager = androidx.recyclerview.widget.GridLayoutManager(this, 2)
        recyclerBackgrounds.adapter = adapter
        
        buttonCancel.setOnClickListener {
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
            dialog.dismiss()
        }
        
        buttonConfirm.setOnClickListener {
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
            
            if (tempSelectedBackground == null) {
                Toast.makeText(this, "Please select a background", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            selectedBackgroundRes = tempSelectedBackground
            selectedBackgroundUri = null
            
            // Save to SharedPreferences
            saveBackgroundPreference(TYPE_RESOURCE, null, tempSelectedBackground)
            
            Toast.makeText(this, "Background selected successfully", Toast.LENGTH_SHORT).show()
            
            // Update UI preview if needed
            updateBackgroundPreview()
            
            dialog.dismiss()
        }
        
        dialog.show()
    }
    
    /**
     * Lưu background preference
     */
    private fun saveBackgroundPreference(type: String, uri: String?, resId: Int?) {
        val prefs = getSharedPreferences(PREF_SELECTED_BACKGROUND, MODE_PRIVATE)
        prefs.edit().apply {
            putString(PREF_BACKGROUND_TYPE, type)
            if (type == TYPE_URI) {
                putString(PREF_BACKGROUND_URI, uri)
                remove(PREF_BACKGROUND_RES)
            } else {
                putInt(PREF_BACKGROUND_RES, resId ?: 0)
                remove(PREF_BACKGROUND_URI)
            }
            apply()
        }
    }
    
    /**
     * Cập nhật preview background trong UI
     */
    private fun updateBackgroundPreview() {
        when {
            selectedBackgroundUri != null -> {
                try {
                    imageBackgroundPreview.setImageURI(selectedBackgroundUri)
                    imageBackgroundPreview.imageTintList = null
                    imageBackgroundPreview.scaleType = ImageView.ScaleType.CENTER_CROP
                } catch (e: Exception) {
                    Log.e(TAG, "Error loading background preview", e)
                }
            }
            selectedBackgroundRes != null -> {
                imageBackgroundPreview.setImageResource(selectedBackgroundRes!!)
                imageBackgroundPreview.imageTintList = null
                imageBackgroundPreview.scaleType = ImageView.ScaleType.CENTER_CROP
            }
            else -> {
                imageBackgroundPreview.setImageResource(R.drawable.ic_image)
                imageBackgroundPreview.imageTintList = ContextCompat.getColorStateList(this, R.color.text_secondary)
                imageBackgroundPreview.scaleType = ImageView.ScaleType.CENTER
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
        
        // Hide setup UI and show countdown progress
        showCountdownProgress(countdown)
    }
    
    /**
     * Hiển thị countdown progress UI và bắt đầu countdown
     */
    private fun showCountdownProgress(seconds: Int) {
        // Hide setup cards
        cardContactSelection.visibility = View.GONE
        cardPhoneNumberDisplay.visibility = View.GONE
        findViewById<CardView>(R.id.card_call_type).visibility = View.GONE
        cardCountdownSettings.visibility = View.GONE
        buttonStart.visibility = View.GONE
        buttonBack.visibility = View.GONE
        
        // Show countdown progress card
        cardCountdownProgress.visibility = View.VISIBLE
        
        // Setup countdown UI
        val callTypeText = if (selectedCallType == FakeCallType.INCOMING) "Incoming" else "Outgoing"
        textCountdownContact.text = "$callTypeText call from ${selectedContact?.displayName}"
        textCountdownTimer.text = seconds.toString()
        progressCountdown.max = seconds
        progressCountdown.progress = 0
        
        // Start countdown timer
        startLocalCountdown(seconds)
    }
    
    /**
     * Bắt đầu countdown timer local trong Activity
     */
    private fun startLocalCountdown(seconds: Int) {
        localCountDownTimer = object : CountDownTimer((seconds * 1000).toLong(), 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val remainingSeconds = (millisUntilFinished / 1000).toInt()
                
                // Update UI
                textCountdownTimer.text = remainingSeconds.toString()
                progressCountdown.progress = seconds - remainingSeconds
                
                Log.d(TAG, "Countdown: $remainingSeconds seconds remaining")
            }
            
            override fun onFinish() {
                Log.d(TAG, "Countdown finished, starting fake call activity")
                
                // Start fake call activity
                startFakeCallActivity()
            }
        }
        
        localCountDownTimer?.start()
    }
    
    /**
     * Cancel countdown
     */
    private fun cancelCountdown() {
        localCountDownTimer?.cancel()
        localCountDownTimer = null
        
        Toast.makeText(this, "Fake call cancelled", Toast.LENGTH_SHORT).show()
        
        // Return to setup UI
        showSetupUI()
    }
    
    /**
     * Hiển thị lại setup UI
     */
    private fun showSetupUI() {
        // Show setup cards
        cardContactSelection.visibility = View.VISIBLE
        if (selectedContact != null) {
            cardPhoneNumberDisplay.visibility = View.VISIBLE
        }
        findViewById<CardView>(R.id.card_call_type).visibility = View.VISIBLE
        cardCountdownSettings.visibility = View.VISIBLE
        buttonStart.visibility = View.VISIBLE
        buttonBack.visibility = View.VISIBLE
        
        // Hide countdown progress
        cardCountdownProgress.visibility = View.GONE
    }
    
    /**
     * Khởi động activity cuộc gọi giả định
     */
    private fun startFakeCallActivity() {
        val contact = selectedContact ?: return
        
        val activityClass = when (selectedCallType) {
            FakeCallType.INCOMING -> IncomingCallActivity::class.java
            FakeCallType.OUTGOING -> CallActivity::class.java
        }
        
        val intent = Intent(this, activityClass).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or 
                   Intent.FLAG_ACTIVITY_CLEAR_TOP or
                   Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(FakeCallManager.EXTRA_FAKE_CALL, true)
            putExtra(FakeCallManager.EXTRA_FAKE_CALL_TYPE, selectedCallType.name)
            putExtra(FakeCallManager.EXTRA_FAKE_CALL_CONTACT, contact)
            putExtra(CallActivity.EXTRA_CALL_DISPLAY_NAME, contact.displayName)
            putExtra(CallActivity.EXTRA_CALL_HANDLE, contact.phoneNumber)
            putExtra(CallActivity.EXTRA_CALL_STATE, 
                if (selectedCallType == FakeCallType.INCOMING) 2 else 1)
            putExtra("call_type", if (selectedCallType == FakeCallType.INCOMING) "incoming" else "outgoing")
            
            // Pass background information
            if (selectedBackgroundUri != null) {
                putExtra(EXTRA_BACKGROUND_TYPE, TYPE_URI)
                putExtra(EXTRA_BACKGROUND_URI, selectedBackgroundUri.toString())
            } else if (selectedBackgroundRes != null) {
                putExtra(EXTRA_BACKGROUND_TYPE, TYPE_RESOURCE)
                putExtra(EXTRA_BACKGROUND_RES, selectedBackgroundRes!!)
            }
        }
        
        try {
            startActivity(intent)
            Log.d(TAG, "Fake call activity started: ${activityClass.simpleName}")
            finish()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start fake call activity", e)
            Toast.makeText(this, "Failed to start fake call: ${e.message}", Toast.LENGTH_SHORT).show()
            
            // Return to setup UI
            showSetupUI()
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        
        // Cancel local countdown timer
        localCountDownTimer?.cancel()
        localCountDownTimer = null
        
        // Dismiss loading dialog if showing
        loadingDialog?.dismiss()
        loadingDialog = null
        
        // Cleanup fake call manager
        fakeCallManager.cleanup()
    }
}
