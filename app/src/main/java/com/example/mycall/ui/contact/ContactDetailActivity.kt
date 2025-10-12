package com.example.mycall.ui.contact

import android.Manifest
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle

import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.provider.MediaStore
import android.text.TextWatcher
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.imageview.ShapeableImageView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.appbar.CollapsingToolbarLayout
import com.example.mycall.R
import com.example.mycall.data.contact.Contact
import com.example.mycall.data.contact.ContactNoteManager
import com.example.mycall.data.sim.SIMHelper
import com.example.mycall.data.sim.SIMAccount
import com.example.mycall.data.sim.SIMContactsHelper
import com.example.mycall.ui.contacts.SIMSelectionDialog
import com.example.mycall.call.CallOutgoingManager
import com.example.mycall.call.CallScreeningHelper
import com.example.mycall.utils.AvatarHelper
import com.example.mycall.utils.PhoneNumberCopyDialog
import com.example.mycall.ui.adapter.SimplePhoneNumberAdapter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream

class ContactDetailActivity : AppCompatActivity() {

    private lateinit var contact: Contact
    private lateinit var simHelper: SIMHelper
    private lateinit var callOutgoingManager: CallOutgoingManager
    private lateinit var simContactsHelper: SIMContactsHelper
    private lateinit var contactNoteManager: ContactNoteManager
    private lateinit var callScreeningHelper: CallScreeningHelper
    private lateinit var avatarHelper: AvatarHelper
    private var favoriteStatusChanged = false
    private var noteChanged = false
    private var blockStatusChanged = false
    private var contactPhotoUri: Uri? = null
    private var pendingPhotoUri: Uri? = null // URI đang chờ permission để lưu
    
    // Handler và Runnable để debounce note saving
    private val noteSaveHandler = Handler(Looper.getMainLooper())
    private var noteSaveRunnable: Runnable? = null
    private var isLoadingNote = false // Flag để tránh trigger save khi load
    
    // Các thành phần giao diện người dùng
    private lateinit var buttonBack: ImageView
    private lateinit var buttonEdit: Button
    private lateinit var imageContactAvatar: ShapeableImageView
    private lateinit var imageContactPhotoAvatar: ShapeableImageView
    private lateinit var textContactName: TextView
    private lateinit var editTextNote: EditText
    private lateinit var recyclerViewPhoneNumbers: RecyclerView
    private lateinit var phoneNumberAdapter: SimplePhoneNumberAdapter
    private lateinit var cardContactPhotoPoster: LinearLayout
    
    // Các thành phần CollapsingToolbarLayout
    private lateinit var appBarLayout: AppBarLayout
    private lateinit var collapsingToolbar: CollapsingToolbarLayout
    private lateinit var layoutContactInfo: LinearLayout
    private lateinit var layoutCompactContactInfo: LinearLayout
    private lateinit var imageCompactAvatar: ShapeableImageView
    private lateinit var textCompactName: TextView
    
    // Các thành phần hành động
    private lateinit var actionSendMessage: LinearLayout
    private lateinit var actionShareContact: LinearLayout
    private lateinit var actionAddFavorite: LinearLayout
    private lateinit var actionResetAvatar: LinearLayout
    private lateinit var actionBlockCaller: LinearLayout
    private lateinit var textFavoriteAction: TextView
    
    // ActivityResultLauncher cho việc chọn ảnh từ thư viện
    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            handleSelectedImage(it)
        }
    }
    
    // ActivityResultLauncher cho việc xin quyền truy cập ảnh
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            openImagePicker()
        } else {
            Toast.makeText(this, "Permission denied. Cannot access photos.", Toast.LENGTH_SHORT).show()
        }
    }
    
    // ActivityResultLauncher cho việc xin quyền WRITE_CONTACTS
    private val requestWriteContactsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            // Quyền được cấp, tiếp tục lưu ảnh
            pendingPhotoUri?.let { uri ->
                saveContactPhotoWithPermission(uri)
                pendingPhotoUri = null
            }
        } else {
            Toast.makeText(
                this,
                "Permission denied. Photo updated in app only, not saved to contact.",
                Toast.LENGTH_SHORT
            ).show()
            pendingPhotoUri = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Bật hiển thị edge-to-edge
        WindowCompat.setDecorFitsSystemWindows(window, false)
        
        setContentView(R.layout.activity_contact_detail)
        
        // Thiết lập xử lý system window insets
        setupSystemWindowInsets()
        
        simHelper = SIMHelper(this)
        callOutgoingManager = CallOutgoingManager(this)
        simContactsHelper = SIMContactsHelper(this)
        contactNoteManager = ContactNoteManager(this)
        callScreeningHelper = CallScreeningHelper(this)
        avatarHelper = AvatarHelper(this)
        
        // Lấy dữ liệu liên hệ từ intent
        val contactName = intent.getStringExtra(EXTRA_CONTACT_NAME)
        val contactPhone = intent.getStringExtra(EXTRA_CONTACT_PHONE)
        val contactSimId = intent.getIntExtra(EXTRA_CONTACT_SIM_ID, -1)
        val contactSimName = intent.getStringExtra(EXTRA_CONTACT_SIM_NAME) ?: ""
        val contactEmail = intent.getStringExtra(EXTRA_CONTACT_EMAIL)
        val contactFavorite = intent.getBooleanExtra(EXTRA_CONTACT_FAVORITE, false)
        
        // Log để debug
        android.util.Log.d("ContactDetailActivity", "Contact name from intent: $contactName")
        android.util.Log.d("ContactDetailActivity", "Contact phone from intent: $contactPhone")
        
        if (contactName == null || contactPhone == null) {
            Toast.makeText(this, "No contact information found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        
        // Kiểm tra trạng thái favorite từ SIM storage
        val isFavoriteFromSIM = simContactsHelper.isContactFavorite(contactPhone)
        val finalFavoriteStatus = contactFavorite || isFavoriteFromSIM
        
        // Kiểm tra trạng thái chặn thực tế từ CallScreeningHelper
        val actualBlockStatus = callScreeningHelper.isBlockedNumber(contactPhone)
        val intentBlockStatus = intent.getBooleanExtra(EXTRA_CONTACT_BLOCKED, false)
        
        contact = Contact(
            id = 0, // Chúng ta không có ID thực tế
            displayName = contactName,
            phoneNumber = contactPhone,
            simId = contactSimId,
            simName = contactSimName,
            email = contactEmail,
            isFavorite = finalFavoriteStatus,
            note = intent.getStringExtra(EXTRA_CONTACT_NOTE),
            isEmergency = intent.getBooleanExtra(EXTRA_CONTACT_EMERGENCY, false),
            isBlocked = actualBlockStatus // Sử dụng trạng thái thực tế thay vì từ intent
        )
        
        // Log để debug
        Log.d("ContactDetailActivity", "Contact block status - Intent: $intentBlockStatus, Actual: $actualBlockStatus")
        
        initViews()
        setupRecyclerView()
        setupClickListeners()
        setupCollapsingToolbar()
        setupBackPressedCallback()
        displayContactInfo()
    }
    
    override fun onResume() {
        super.onResume()
        // Đồng bộ trạng thái chặn từ CallScreeningHelper khi quay lại
        syncBlockStatus()
    }
    
    override fun onPause() {
        super.onPause()
        // Lưu note ngay lập tức khi rời khỏi activity
        noteSaveRunnable?.let { 
            noteSaveHandler.removeCallbacks(it)
            // Chạy ngay lập tức thay vì chờ
            it.run()
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        // Cleanup handler để tránh memory leak
        noteSaveRunnable?.let { noteSaveHandler.removeCallbacks(it) }
    }
    
    private fun initViews() {
        buttonBack = findViewById(R.id.button_back)
        buttonEdit = findViewById(R.id.button_edit)
        imageContactAvatar = findViewById(R.id.image_contact_avatar)
        imageContactPhotoAvatar = findViewById(R.id.image_contact_photo_avatar)
        textContactName = findViewById(R.id.text_contact_name)
        editTextNote = findViewById(R.id.edit_text_note)
        recyclerViewPhoneNumbers = findViewById(R.id.recycler_view_phone_numbers)
        cardContactPhotoPoster = findViewById(R.id.card_contact_photo_poster)
        
        // Các thành phần CollapsingToolbarLayout
        appBarLayout = findViewById(R.id.app_bar_layout)
        collapsingToolbar = findViewById(R.id.collapsing_toolbar)
        layoutContactInfo = findViewById(R.id.layout_contact_info)
        layoutCompactContactInfo = findViewById(R.id.layout_compact_contact_info)
        imageCompactAvatar = findViewById(R.id.image_compact_avatar)
        textCompactName = findViewById(R.id.text_compact_name)
        
        // Các thành phần hành động
        actionSendMessage = findViewById(R.id.action_send_message)
        actionShareContact = findViewById(R.id.action_share_contact)
        actionAddFavorite = findViewById(R.id.action_add_favorite)
        actionResetAvatar = findViewById(R.id.action_reset_avatar)
        actionBlockCaller = findViewById(R.id.action_block_caller)
        textFavoriteAction = findViewById(R.id.text_favorite_action)
    }
    
    private fun setupRecyclerView() {
        recyclerViewPhoneNumbers.layoutManager = LinearLayoutManager(this)
        phoneNumberAdapter = SimplePhoneNumberAdapter(
            emptyList(),
            onCallClick = { phoneNumber ->
                // Xử lý click số điện thoại - thực hiện cuộc gọi
                makeCall(phoneNumber)
            },
            onLongPress = { view, phoneNumber ->
                // Xử lý long press - hiển thị popup menu copy
                PhoneNumberCopyDialog.show(this, view, phoneNumber)
            }
        )
        recyclerViewPhoneNumbers.adapter = phoneNumberAdapter
    }
    
    private fun setupClickListeners() {
        buttonBack.setOnClickListener {
            // Trở về trang trước đó
            onBackPressedDispatcher.onBackPressed()
        }
        
        buttonEdit.setOnClickListener {
            // Mở trang chỉnh sửa contact mặc định của điện thoại
            openContactEditor()
        }
        
        // Click listener cho card Contact Photo & Poster
        cardContactPhotoPoster.setOnClickListener {
            requestImagePermissionAndPick()
        }
        
        // Các nút hành động
        findViewById<LinearLayout>(R.id.layout_action_buttons).let { actionLayout ->
            // Nút tin nhắn
            actionLayout.getChildAt(0).setOnClickListener {
                sendMessage()
            }
            
            // Nút gọi điện
            actionLayout.getChildAt(1).setOnClickListener {
                makeCall()
            }
            
            // Nút video call
            actionLayout.getChildAt(2).setOnClickListener {
                makeVideoCall()
            }
            
            // Nút email
            actionLayout.getChildAt(3).setOnClickListener {
                sendEmail()
            }
            
            // Nút thanh toán
            actionLayout.getChildAt(4).setOnClickListener {
                // TODO: Triển khai chức năng thanh toán
                Toast.makeText(this, "Payment function will be added later", Toast.LENGTH_SHORT).show()
            }
        }
        
        // Các listener hành động
        actionSendMessage.setOnClickListener {
            sendMessage()
        }
        
        actionShareContact.setOnClickListener {
            shareContact()
        }
        
        actionAddFavorite.setOnClickListener {
            toggleFavorite()
        }
        
        actionResetAvatar.setOnClickListener {
            resetAvatar()
        }
        
        actionBlockCaller.setOnClickListener {
            toggleBlock()
        }
        
        // Thêm text watcher cho ghi chú với debouncing
        editTextNote.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                // Bỏ qua nếu đang load note từ database
                if (isLoadingNote) {
                    return
                }
                
                // Hủy runnable trước đó (nếu có)
                noteSaveRunnable?.let { noteSaveHandler.removeCallbacks(it) }
                
                // Tạo runnable mới để lưu sau 500ms
                noteSaveRunnable = Runnable {
                    saveContactNoteToDatabase()
                }
                
                // Đặt lịch lưu sau 500ms (debouncing)
                noteSaveHandler.postDelayed(noteSaveRunnable!!, 500)
            }
        })
    }
    
    private fun setupCollapsingToolbar() {
        // Đơn giản hóa animation với hiệu ứng mượt mà
        appBarLayout.addOnOffsetChangedListener(AppBarLayout.OnOffsetChangedListener { appBarLayout, verticalOffset ->
            val totalScrollRange = appBarLayout.totalScrollRange
            val collapsePercentage = Math.abs(verticalOffset).toFloat() / totalScrollRange.toFloat()
            
            // Tính toán progress cho animation (0.0 -> 1.0)
            val animationProgress = collapsePercentage.coerceIn(0f, 1f)
            
            // === HIỆU ỨNG CHO AVATAR CHÍNH (biến mất dần từ dưới lên) ===
            layoutContactInfo.alpha = 1f - animationProgress
            
            val scale = 1f - (animationProgress * 0.3f)
            layoutContactInfo.scaleX = scale
            layoutContactInfo.scaleY = scale
            
            val slideDownDistance = animationProgress * 100f
            layoutContactInfo.translationY = slideDownDistance
            
            // === HIỆU ỨNG CHO COMPACT AVATAR (xuất hiện từ dưới lên) ===
            layoutCompactContactInfo.alpha = animationProgress
            
            val slideUpDistance = (1f - animationProgress) * 80f
            layoutCompactContactInfo.translationY = slideUpDistance
            
            if (animationProgress > 0.1f) {
                layoutCompactContactInfo.visibility = android.view.View.VISIBLE
            } else {
                layoutCompactContactInfo.visibility = android.view.View.GONE
            }
        })
    }
    
    private fun displayContactInfo() {
        textContactName.text = contact.displayName
        
        // Load ảnh từ Contacts Database
        loadContactPhoto()
        
        // Tải ghi chú từ cơ sở dữ liệu Danh bạ
        loadContactNote()
        
        // Thiết lập số điện thoại RecyclerView
        setupPhoneNumbersRecyclerView()
        
        // Cập nhật văn bản hành động dựa trên trạng thái hiện tại
        updateActionTexts()
    }
    
    /**
     * Load ảnh contact từ Contacts Database
     * Nếu không có ảnh thì tạo avatar từ chữ cái đầu
     */
    private fun loadContactPhoto() {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val photoUri = withContext(Dispatchers.IO) {
                    getContactPhotoUri(contact.phoneNumber)
                }
                
                // Đặt ảnh đại diện - avatarHelper sẽ tự động fallback sang chữ cái nếu photoUri null
                setAvatarWithPhoto(contact.displayName, photoUri)
                setContactPhotoAvatarWithPhoto(contact.displayName, photoUri)
                setCompactAvatarWithPhoto(contact.displayName, photoUri)
                
                if (photoUri != null) {
                    Log.d("ContactDetailActivity", "Loaded contact photo from database: $photoUri")
                } else {
                    Log.d("ContactDetailActivity", "No photo in database, using initials avatar")
                }
            } catch (e: Exception) {
                Log.e("ContactDetailActivity", "Error loading contact photo", e)
                // Fallback sang avatar với chữ cái đầu
                setAvatarWithPhoto(contact.displayName, null)
                setContactPhotoAvatarWithPhoto(contact.displayName, null)
                setCompactAvatarWithPhoto(contact.displayName, null)
            }
        }
    }
    
    private fun setupPhoneNumbersRecyclerView() {
            // Lấy tất cả số điện thoại từ intent
        val contactPhoneNumbers = intent.getStringArrayListExtra(EXTRA_CONTACT_PHONE_NUMBERS)
            ?: arrayListOf(contact.phoneNumber)
        
        // Loại bỏ trùng lặp và lưu lại
        val phoneNumbers = contactPhoneNumbers.distinct()
        
        phoneNumberAdapter = SimplePhoneNumberAdapter(
            phoneNumbers,
            onCallClick = { phoneNumber ->
                makeCall(phoneNumber)
            },
            onLongPress = { view, phoneNumber ->
                // Xử lý long press - hiển thị popup menu copy
                PhoneNumberCopyDialog.show(this, view, phoneNumber)
            }
        )
        recyclerViewPhoneNumbers.adapter = phoneNumberAdapter
    }
    
    private fun openContactEditor() {
        try {
            // Tìm contact thông qua số điện thoại
            val normalizedPhone = contact.phoneNumber.replace(Regex("[\\s-()]"), "")
            val lookupUri = ContactsContract.PhoneLookup.CONTENT_FILTER_URI
            val phoneUri = Uri.withAppendedPath(lookupUri, Uri.encode(normalizedPhone))
            
            var contactLookupUri: Uri? = null
            
            // Query để lấy lookup URI
            contentResolver.query(
                phoneUri,
                arrayOf(
                    ContactsContract.PhoneLookup._ID,
                    ContactsContract.PhoneLookup.LOOKUP_KEY
                ),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val contactId = cursor.getLong(0)
                    val lookupKey = cursor.getString(1)
                    
                    // Tạo lookup URI (URI này ổn định hơn contact ID)
                    contactLookupUri = ContactsContract.Contacts.getLookupUri(contactId, lookupKey)
                    
                    Log.d("ContactDetailActivity", "Found contact - ID: $contactId, Lookup: $lookupKey")
                }
            }
            
            if (contactLookupUri != null) {
                // Mở contact editor với lookup URI
                val editIntent = Intent(Intent.ACTION_EDIT).apply {
                    data = contactLookupUri
                }
                
                if (editIntent.resolveActivity(packageManager) != null) {
                    startActivity(editIntent)
                } else {
                    Toast.makeText(this, "No app found to edit contact", Toast.LENGTH_SHORT).show()
                }
            } else {
                // Không tìm thấy contact - có thể đây là contact từ SIM hoặc contact tạm
                Log.w("ContactDetailActivity", "Contact not found in database for phone: ${contact.phoneNumber}")
                
                // Fallback: Mở app Contacts để người dùng tự tìm
                val contactsIntent = Intent(Intent.ACTION_VIEW).apply {
                    type = ContactsContract.Contacts.CONTENT_TYPE
                }
                
                if (contactsIntent.resolveActivity(packageManager) != null) {
                    startActivity(contactsIntent)
                    Toast.makeText(
                        this,
                        "Contact not found in system. Opening Contacts app...",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(this, "Cannot open contact editor", Toast.LENGTH_SHORT).show()
                }
            }
            
        } catch (e: SecurityException) {
            Log.e("ContactDetailActivity", "Permission denied to access contacts", e)
            Toast.makeText(this, "Permission denied to access contacts", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.e("ContactDetailActivity", "Error opening contact editor", e)
            Toast.makeText(this, "Cannot open contact editor: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun makeCall(phoneNumber: String) {
        if (checkCallPermission()) {
            // Kiểm tra có thể thực hiện cuộc gọi không
            if (!callOutgoingManager.canMakeCall(phoneNumber)) {
                val error = callOutgoingManager.getCallError(phoneNumber)
                Toast.makeText(this, error ?: "Unable to make call", Toast.LENGTH_SHORT).show()
                return
            }
            
            // Kiểm tra số lượng SIM
            val availableSIMs = simHelper.getAvailableSIMCards()
            if (availableSIMs.size == 1) {
                // Chỉ có 1 SIM - tự động sử dụng luôn
                performCall(phoneNumber, availableSIMs[0], false)
            } else {
                // Nhiều SIM - hiển thị dialog chọn
                val dialog = SIMSelectionDialog(availableSIMs) { selectedSIM ->
                    performCall(phoneNumber, selectedSIM, false)
                }
                dialog.show(supportFragmentManager, "sim_selection_phone_number")
            }
        } else {
            requestCallPermission()
        }
    }
    
    private fun setAvatarWithPhoto(name: String, photoUri: Uri?) {
        avatarHelper.setupAvatar(imageContactAvatar, name, photoUri?.toString())
    }
    
    private fun setContactPhotoAvatarWithPhoto(name: String, photoUri: Uri?) {
        avatarHelper.setupAvatar(imageContactPhotoAvatar, name, photoUri?.toString())
    }
    
    private fun setCompactAvatarWithPhoto(name: String, photoUri: Uri?) {
        avatarHelper.setupAvatar(imageCompactAvatar, name, photoUri?.toString())
        textCompactName.text = name
    }
    
    private fun makeCall() {
        if (checkCallPermission()) {
            // Kiểm tra có thể thực hiện cuộc gọi không
            if (!callOutgoingManager.canMakeCall(contact.phoneNumber)) {
                val error = callOutgoingManager.getCallError(contact.phoneNumber)
                Toast.makeText(this, error ?: "Unable to make call", Toast.LENGTH_SHORT).show()
                return
            }
            
            // Kiểm tra số lượng SIM
            val availableSIMs = simHelper.getAvailableSIMCards()
            if (availableSIMs.size == 1) {
                // Chỉ có 1 SIM - tự động sử dụng luôn
                performCall(contact.phoneNumber, availableSIMs[0], false)
            } else {
                // Nhiều SIM - hiển thị dialog chọn
                val dialog = SIMSelectionDialog(availableSIMs) { selectedSIM ->
                    performCall(contact.phoneNumber, selectedSIM, false)
                }
                dialog.show(supportFragmentManager, "sim_selection_call")
            }
        } else {
            requestCallPermission()
        }
    }
    
    private fun makeVideoCall() {
        // Chức năng video call sẽ được thêm vào sau
        Toast.makeText(this, "Make video calling feature will be added later", Toast.LENGTH_SHORT).show()
    }
    
    /**
     * Thực hiện cuộc gọi với SIM đã chọn
     */
    private fun performCall(phoneNumber: String, simAccount: SIMAccount, isVideoCall: Boolean) {
        try {
            val callType = if (isVideoCall) "video call" else "call"
            android.util.Log.d("ContactDetailActivity", "Making $callType to: $phoneNumber with SIM: ${simAccount.displayName}")
            android.util.Log.d("ContactDetailActivity", "Contact display name: ${contact.displayName}")
            android.util.Log.d("ContactDetailActivity", "Contact phone number: ${contact.phoneNumber}")
            
            val success = callOutgoingManager.makeOutgoingCall(
                phoneNumber = phoneNumber,
                callerDisplayName = contact.displayName,
                simAccount = simAccount
            )
            
            if (success) {
                android.util.Log.d("ContactDetailActivity", "$callType initiated successfully")
                // Lưu SIM đã sử dụng cho số này
                simHelper.saveCustomSIM(phoneNumber, simAccount)
            } else {
                Toast.makeText(this, "Unable to make call", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            android.util.Log.e("ContactDetailActivity", "Error making call", e)
            Toast.makeText(this, "Error while making call: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun sendMessage() {
        val intent = Intent(Intent.ACTION_SENDTO)
        intent.data = Uri.parse("sms:${contact.phoneNumber}")
        startActivity(intent)
    }
    
    private fun sendEmail() {
        // TODO: Triển khai chức năng email nếu liên hệ có email
        Toast.makeText(this, "Email sending function will be added later", Toast.LENGTH_SHORT).show()
    }
    
    private fun shareContact() {
        val shareIntent = Intent(Intent.ACTION_SEND)
        shareIntent.type = "text/plain"
        val shareText = "Contact: ${contact.displayName}\nPhone number: ${contact.phoneNumber}"
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText)
        startActivity(Intent.createChooser(shareIntent, "Share contact"))
    }
    
    private fun toggleFavorite() {
        val wasFavorite = contact.isFavorite
        val newFavoriteStatus = !wasFavorite
        
        // BƯỚC 1: Cập nhật UI ngay lập tức (immediate visual feedback)
        contact = contact.copy(isFavorite = newFavoriteStatus)
        updateActionTexts()
        
        // BƯỚC 2: Thực hiện storage operations trong background thread
        Thread {
            try {
                // Đồng bộ với SIM storage (SharedPreferences)
                if (newFavoriteStatus) {
                    simContactsHelper.markContactAsFavorite(contact.phoneNumber)
                } else {
                    simContactsHelper.unmarkContactAsFavorite(contact.phoneNumber)
                }
                
                // Cập nhật STARRED trong Android Contacts Database
                val systemUpdateSuccess = updateSystemContactStarred(contact.phoneNumber, newFavoriteStatus)
                if (systemUpdateSuccess) {
                    Log.d("ContactDetailActivity", "✓ Successfully updated STARRED in system contacts")
                } else {
                    Log.w("ContactDetailActivity", "⚠ Failed to update STARRED in system contacts (contact may not exist)")
                }
                
                // Lưu ghi chú liên hệ và thông báo thay đổi
                runOnUiThread {
                    saveContactNoteToDatabase()
                    notifyFavoritesChange()
                    
                    // Đánh dấu rằng favorite status đã thay đổi
                    favoriteStatusChanged = true
                    
                    val message = if (newFavoriteStatus) {
                        "Added ${contact.displayName} to favorites"
                    } else {
                        "Removed ${contact.displayName} from favorites"
                    }
                    Toast.makeText(this@ContactDetailActivity, message, Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                // Nếu có lỗi, rollback UI changes
                runOnUiThread {
                    contact = contact.copy(isFavorite = wasFavorite)
                    updateActionTexts()
                    Toast.makeText(this@ContactDetailActivity, "Error updating favorite status", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }
    
    private fun notifyFavoritesChange() {
        // Gửi thông báo phát sóng để thông báo cho FavoritesFragment về sự thay đổi
        val intent = Intent("com.example.mycall.FAVORITES_CHANGED").apply {
            putExtra("contact_name", contact.displayName)
            putExtra("contact_phone", contact.phoneNumber)
            putExtra("contact_sim_id", contact.simId)
            putExtra("contact_sim_name", contact.simName)
            putExtra("contact_email", contact.email)
            putExtra("contact_favorite", contact.isFavorite)
            putExtra("contact_note", contact.note)
            putExtra("contact_emergency", contact.isEmergency)
            putExtra("contact_blocked", contact.isBlocked)
            putExtra("contact_photo_uri", contact.photoUri)
            putExtra("is_favorite", contact.isFavorite)
        }
        sendBroadcast(intent)
    }
    
    /**
     * Cập nhật trạng thái STARRED trong Android Contacts Database
     * Điều này đảm bảo favorite được đồng bộ với ứng dụng Contacts mặc định
     */
    private fun updateSystemContactStarred(phoneNumber: String, starred: Boolean): Boolean {
        try {
            // Tìm contact ID từ phone number
            val normalizedPhone = phoneNumber.replace(Regex("[\\s\\-().]"), "")
            val lookupUri = ContactsContract.PhoneLookup.CONTENT_FILTER_URI
            val phoneUri = Uri.withAppendedPath(lookupUri, Uri.encode(normalizedPhone))
            
            var contactId: Long? = null
            contentResolver.query(
                phoneUri,
                arrayOf(ContactsContract.PhoneLookup._ID),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    contactId = cursor.getLong(0)
                }
            }
            
            if (contactId == null) {
                Log.w("ContactDetailActivity", "Contact not found in system for phone: $phoneNumber")
                return false
            }
            
            // Cập nhật STARRED field
            val values = android.content.ContentValues().apply {
                put(ContactsContract.Contacts.STARRED, if (starred) 1 else 0)
            }
            
            val contactUri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId!!)
            val rowsUpdated = contentResolver.update(contactUri, values, null, null)
            
            Log.d("ContactDetailActivity", "Updated STARRED=$starred for contact $contactId: $rowsUpdated rows")
            return rowsUpdated > 0
            
        } catch (e: SecurityException) {
            Log.e("ContactDetailActivity", "Permission denied to update contact STARRED", e)
            return false
        } catch (e: Exception) {
            Log.e("ContactDetailActivity", "Error updating system contact STARRED", e)
            return false
        }
    }
    
    /**
     * Reset avatar về chữ cái đầu - xóa ảnh avatar hiện tại
     */
    private fun resetAvatar() {
        // Hiển thị custom dialog trước khi reset
        val dialog = ResetAvatarDialog(
            context = this,
            contactName = contact.displayName,
            onConfirmReset = {
                performResetAvatar()
            },
            onCancelClick = {
                // Dialog bị cancel - không làm gì cả
            }
        )
        dialog.show()
    }
    
    /**
     * Thực hiện reset avatar
     */
    private fun performResetAvatar() {
        // Hiển thị loading toast
        Toast.makeText(this, "Resetting avatar...", Toast.LENGTH_SHORT).show()
        
        // Reset UI ngay lập tức - hiển thị avatar chữ cái
        setAvatarWithPhoto(contact.displayName, null)
        setContactPhotoAvatarWithPhoto(contact.displayName, null)
        setCompactAvatarWithPhoto(contact.displayName, null)
        
        // Xóa ảnh khỏi database trong background
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val success = withContext(Dispatchers.IO) {
                    deleteContactPhotoFromDatabase()
                }
                
                if (success) {
                    Log.d("ContactDetailActivity", "Avatar reset successfully - photo removed from database")
                    Toast.makeText(
                        this@ContactDetailActivity,
                        "Avatar reset to initials successfully!",
                        Toast.LENGTH_SHORT
                    ).show()
                    
                    // Clear cached photo URI
                    contactPhotoUri = null
                } else {
                    Log.w("ContactDetailActivity", "Failed to remove photo from database, but UI updated")
                    Toast.makeText(
                        this@ContactDetailActivity,
                        "Avatar reset in app (database update may have failed)",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Log.e("ContactDetailActivity", "Error resetting avatar", e)
                Toast.makeText(
                    this@ContactDetailActivity,
                    "Avatar reset in app, but error updating database",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    
    /**
     * Xóa ảnh contact khỏi Contacts Database
     */
    private fun deleteContactPhotoFromDatabase(): Boolean {
        try {
            // Bước 1: Tìm RAW_CONTACT_ID từ phone number
            val rawContactId = findRawContactIdByPhoneNumber(contact.phoneNumber)
            if (rawContactId == null) {
                Log.e("ContactDetailActivity", "Cannot find raw contact ID for phone: ${contact.phoneNumber}")
                return false
            }
            
            Log.d("ContactDetailActivity", "Found raw contact ID: $rawContactId for deleting photo")
            
            // Bước 2: Xóa photo row từ Data table
            val photoUri = ContactsContract.Data.CONTENT_URI
            val selection = "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND " +
                    "${ContactsContract.Data.MIMETYPE} = ?"
            val selectionArgs = arrayOf(
                rawContactId.toString(),
                ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE
            )
            
            val deletedRows = contentResolver.delete(photoUri, selection, selectionArgs)
            
            Log.d("ContactDetailActivity", "Deleted $deletedRows photo rows from database")
            return deletedRows > 0
            
        } catch (e: SecurityException) {
            Log.e("ContactDetailActivity", "Permission denied to delete contact photo", e)
            return false
        } catch (e: Exception) {
            Log.e("ContactDetailActivity", "Error deleting photo from contacts database", e)
            return false
        }
    }
    
    private fun toggleBlock() {
        val wasBlocked = contact.isBlocked
        val newBlockedStatus = !wasBlocked
        
        // Cập nhật UI ngay lập tức
        contact = contact.copy(isBlocked = newBlockedStatus)
        updateBlockActionText()
        
        // Thực hiện chặn/bỏ chặn thực tế trong background
        Thread {
            try {
                if (newBlockedStatus) {
                    // Chặn số điện thoại - sử dụng tất cả phương pháp chặn
                    val success = callScreeningHelper.addBlockedNumberToAllMethods(contact.phoneNumber)
                    if (!success) {
                        Log.w("ContactDetailActivity", "Some blocking methods may fail.")
                    }
                    
                    runOnUiThread {
                        Toast.makeText(
                            this@ContactDetailActivity, 
                            "Blocked ${contact.displayName} - They can still call but will be automatically rejected.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else {
                    // Bỏ chặn số điện thoại - sử dụng tất cả phương pháp chặn
                    val success = callScreeningHelper.removeBlockedNumberFromAllMethods(contact.phoneNumber)
                    if (!success) {
                        Log.w("ContactDetailActivity", "Some unblocking methods may fail.")
                    }
                    
                    runOnUiThread {
                        Toast.makeText(
                            this@ContactDetailActivity, 
                            "Unblocked ${contact.displayName} - They can call normally.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                
                Log.d("ContactDetailActivity", "Block status changed for ${contact.phoneNumber}: $newBlockedStatus")
                
                // Đánh dấu rằng block status đã thay đổi
                runOnUiThread {
                    blockStatusChanged = true
                }
                
            } catch (e: Exception) {
                // Nếu có lỗi, rollback UI changes
                runOnUiThread {
                    contact = contact.copy(isBlocked = wasBlocked)
                    updateBlockActionText()
                    Toast.makeText(
                        this@ContactDetailActivity, 
                        "Error when ${if (newBlockedStatus) "block" else "unblock"} caller: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                Log.e("ContactDetailActivity", "Error toggling block status", e)
            }
        }.start()
    }
    
    private fun updateBlockActionText() {
        // Cập nhật text của action block caller
        val blockText = if (contact.isBlocked) "Unblock callers" else "Block caller"
        val textBlockAction = findViewById<TextView>(R.id.text_block_action)
        textBlockAction.text = blockText
        
        // Cập nhật màu sắc
        val textColor = if (contact.isBlocked) android.graphics.Color.parseColor("#4CAF50") else android.graphics.Color.parseColor("#F44336")
        textBlockAction.setTextColor(textColor)
    }
    
    private fun updateActionTexts() {
        textFavoriteAction.text = if (contact.isFavorite) "Remove a favorites" else "Add a favorites"
        updateBlockActionText()
    }
    
    private fun setupBackPressedCallback() {
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Trả về kết quả nếu favorite status, note hoặc block status đã thay đổi
                if (favoriteStatusChanged || noteChanged || blockStatusChanged) {
                    val resultIntent = Intent().apply {
                        putExtra("favorite_changed", favoriteStatusChanged)
                        putExtra("note_changed", noteChanged)
                        putExtra("block_changed", blockStatusChanged)
                        putExtra("phone_number", contact.phoneNumber)
                        putExtra("new_favorite_status", contact.isFavorite)
                        putExtra("new_note", contact.note)
                        putExtra("new_block_status", contact.isBlocked)
                    }
                    setResult(RESULT_OK, resultIntent)
                }
                finish()
            }
        }
        onBackPressedDispatcher.addCallback(this, callback)
    }
    
    /**
     * Load contact note from Contacts database
     */
    private fun loadContactNote() {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val note = withContext(Dispatchers.IO) {
                    contactNoteManager.getContactNoteByPhone(contact.phoneNumber)
                }
                
                // Set flag để tránh trigger TextWatcher khi set text
                isLoadingNote = true
                
                // Đặt ghi chú trong EditText
                editTextNote.setText(note ?: "")
                
                // Reset flag sau khi set text
                isLoadingNote = false
                
                // Cập nhật đối tượng liên hệ
                contact = contact.copy(note = note)
                
                // Log để debug
                Log.d("ContactDetailActivity", "Loaded note from database: ${note?.take(50)}")
                
                // Kiểm tra xem liên hệ có được đồng bộ với Google không
                val isGoogleSynced = withContext(Dispatchers.IO) {
                    contactNoteManager.isContactSyncedWithGoogle(contact.id)
                }
                
                if (isGoogleSynced) {
                    Log.d("ContactDetailActivity", "Contact is synced with Google Account")
                }
            } catch (e: Exception) {
                Log.e("ContactDetailActivity", "Error loading contact note", e)
                
                // Set flag để tránh trigger TextWatcher khi set text
                isLoadingNote = true
                
                // Quay lại ghi chú từ intent nếu tải cơ sở dữ liệu thất bại
                editTextNote.setText(contact.note ?: "")
                
                // Reset flag
                isLoadingNote = false
            }
        }
    }
    
    /**
     * Save contact note to Contacts database
     */
    private fun saveContactNoteToDatabase() {
        val note = editTextNote.text.toString()
        
        Log.d("ContactDetailActivity", "Attempting to save note (${note.length} chars) for ${contact.phoneNumber}")
        
        // Cập nhật đối tượng liên hệ ngay lập tức để đảm bảo tính nhất quán UI
        contact = contact.copy(note = note)
        
        // Lưu vào cơ sở dữ liệu trong background
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val success = withContext(Dispatchers.IO) {
                    contactNoteManager.saveContactNoteByPhone(contact.phoneNumber, note)
                }
                
                if (success) {
                    noteChanged = true
                    Log.d("ContactDetailActivity", "✓ Note saved successfully to Contacts database (${note.length} chars)")
                    
                    // Kiểm tra xem liên hệ có được đồng bộ với Google không
                    val isGoogleSynced = withContext(Dispatchers.IO) {
                        contactNoteManager.isContactSyncedWithGoogle(contact.id)
                    }
                    
                    if (isGoogleSynced) {
                        Log.d("ContactDetailActivity", "✓ Note will be synced with Google Account")
                    }
                } else {
                    Log.e("ContactDetailActivity", "✗ Failed to save note to Contacts database - Contact may not exist in database")
                    // Không hiển thị Toast để tránh làm phiền người dùng khi gõ
                }
            } catch (e: Exception) {
                Log.e("ContactDetailActivity", "✗ Error saving contact note: ${e.message}", e)
            }
        }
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
                    // Quyền được cấp, người dùng có thể thực hiện cuộc gọi ngay bây giờ
                } else {
                    Toast.makeText(this, "Phone call permission required", Toast.LENGTH_SHORT).show()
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
    
    /**
     * Đồng bộ trạng thái chặn từ CallScreeningHelper
     * Được gọi khi onResume() để đảm bảo UI hiển thị đúng trạng thái
     */
    private fun syncBlockStatus() {
        try {
            val isCurrentlyBlocked = callScreeningHelper.isBlockedNumber(contact.phoneNumber)
            val wasBlocked = contact.isBlocked
            
            // Chỉ cập nhật nếu trạng thái thực tế khác với trạng thái hiện tại
            if (isCurrentlyBlocked != wasBlocked) {
                Log.d("ContactDetailActivity", "Syncing block status: $wasBlocked -> $isCurrentlyBlocked for ${contact.phoneNumber}")
                
                // Cập nhật contact object
                contact = contact.copy(isBlocked = isCurrentlyBlocked)
                
                // Cập nhật UI
                updateBlockActionText()
                
                // Không đánh dấu blockStatusChanged = true ở đây vì đây chỉ là đồng bộ
                // blockStatusChanged chỉ được đánh dấu khi người dùng thực hiện thao tác chặn/bỏ chặn
            }
        } catch (e: Exception) {
            Log.e("ContactDetailActivity", "Error syncing block status", e)
        }
    }
    
    /**
     * Yêu cầu quyền truy cập thư viện ảnh và mở image picker
     */
    private fun requestImagePermissionAndPick() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        
        when {
            ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED -> {
                // Quyền đã được cấp, mở image picker
                openImagePicker()
            }
            shouldShowRequestPermissionRationale(permission) -> {
                // Giải thích tại sao cần quyền
                Toast.makeText(
                    this,
                    "Permission needed to select contact photo from gallery",
                    Toast.LENGTH_SHORT
                ).show()
                requestPermissionLauncher.launch(permission)
            }
            else -> {
                // Yêu cầu quyền trực tiếp
                requestPermissionLauncher.launch(permission)
            }
        }
    }
    
    /**
     * Mở image picker để chọn ảnh từ thư viện
     */
    private fun openImagePicker() {
        pickImageLauncher.launch("image/*")
    }
    
    /**
     * Xử lý ảnh đã chọn từ thư viện
     */
    private fun handleSelectedImage(uri: Uri) {
        try {
            Log.d("ContactDetailActivity", "Selected image URI: $uri")
            
            // Lưu URI cho việc sử dụng sau này
            contactPhotoUri = uri
            
            // Đọc và xử lý ảnh trong background thread
            CoroutineScope(Dispatchers.Main).launch {
                try {
                    val bitmap = withContext(Dispatchers.IO) {
                        loadAndProcessImage(uri)
                    }
                    
                    if (bitmap != null) {
                        // Cập nhật tất cả các avatar views
                        updateAllAvatars(bitmap)
                        
                        // Lưu URI của ảnh đã chọn
                        contactPhotoUri = uri
                        
                        // Hiển thị thông báo đang lưu
                        Toast.makeText(
                            this@ContactDetailActivity,
                            "Updating contact photo...",
                            Toast.LENGTH_SHORT
                        ).show()
                        
                        // Lưu ảnh vào contact database
                        saveContactPhoto(uri)
                    } else {
                        Toast.makeText(
                            this@ContactDetailActivity,
                            "Failed to load image",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } catch (e: Exception) {
                    Log.e("ContactDetailActivity", "Error processing image", e)
                    Toast.makeText(
                        this@ContactDetailActivity,
                        "Error processing image: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        } catch (e: Exception) {
            Log.e("ContactDetailActivity", "Error handling selected image", e)
            Toast.makeText(this, "Error selecting image: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    /**
     * Load và xử lý ảnh từ URI - resize và crop nếu cần
     */
    private fun loadAndProcessImage(uri: Uri): Bitmap? {
        var inputStream: InputStream? = null
        try {
            // Đọc ảnh từ URI
            inputStream = contentResolver.openInputStream(uri)
            if (inputStream == null) {
                Log.e("ContactDetailActivity", "Cannot open input stream for URI: $uri")
                return null
            }
            
            // Decode ảnh với options để kiểm tra kích thước
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeStream(inputStream, null, options)
            inputStream.close()
            
            // Tính toán inSampleSize để giảm kích thước ảnh nếu quá lớn
            val targetSize = 512 // Kích thước mục tiêu (512x512)
            options.inSampleSize = calculateInSampleSize(options, targetSize, targetSize)
            options.inJustDecodeBounds = false
            
            // Đọc lại ảnh với sample size đã tính toán
            inputStream = contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream, null, options)
            inputStream?.close()
            
            if (bitmap == null) {
                Log.e("ContactDetailActivity", "Failed to decode bitmap from URI")
                return null
            }
            
            // Crop và resize ảnh thành hình vuông
            return cropAndResizeBitmap(bitmap, targetSize)
            
        } catch (e: Exception) {
            Log.e("ContactDetailActivity", "Error loading image", e)
            return null
        } finally {
            try {
                inputStream?.close()
            } catch (e: Exception) {
                Log.e("ContactDetailActivity", "Error closing input stream", e)
            }
        }
    }
    
    /**
     * Tính toán inSampleSize để resize ảnh
     */
    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1
        
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            
            while ((halfHeight / inSampleSize) >= reqHeight && 
                   (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        
        return inSampleSize
    }
    
    /**
     * Crop và resize bitmap thành hình vuông
     */
    private fun cropAndResizeBitmap(source: Bitmap, targetSize: Int): Bitmap {
        val width = source.width
        val height = source.height
        
        // Tính toán kích thước crop (lấy phần vuông ở giữa)
        val size = minOf(width, height)
        val x = (width - size) / 2
        val y = (height - size) / 2
        
        // Crop thành hình vuông
        val croppedBitmap = Bitmap.createBitmap(source, x, y, size, size)
        
        // Resize về kích thước mục tiêu
        val resizedBitmap = Bitmap.createScaledBitmap(croppedBitmap, targetSize, targetSize, true)
        
        // Giải phóng bộ nhớ
        if (croppedBitmap != resizedBitmap) {
            croppedBitmap.recycle()
        }
        if (source != croppedBitmap) {
            source.recycle()
        }
        
        return resizedBitmap
    }
    
    /**
     * Cập nhật tất cả các avatar views với bitmap mới
     */
    private fun updateAllAvatars(bitmap: Bitmap) {
        // Cập nhật avatar chính (lớn)
        imageContactAvatar.setImageBitmap(bitmap)
        imageContactAvatar.scaleType = ImageView.ScaleType.CENTER_CROP
        
        // Cập nhật avatar trong card Contact Photo & Poster
        imageContactPhotoAvatar.setImageBitmap(bitmap)
        imageContactPhotoAvatar.scaleType = ImageView.ScaleType.CENTER_CROP
        
        // Cập nhật compact avatar trong toolbar
        imageCompactAvatar.setImageBitmap(bitmap)
        imageCompactAvatar.scaleType = ImageView.ScaleType.CENTER_CROP
    }
    
    /**
     * Lưu ảnh contact vào Android Contacts Database (kiểm tra quyền trước)
     */
    private fun saveContactPhoto(uri: Uri) {
        // Kiểm tra quyền WRITE_CONTACTS
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.WRITE_CONTACTS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            // Đã có quyền, lưu ngay
            saveContactPhotoWithPermission(uri)
        } else {
            // Chưa có quyền, xin quyền
            pendingPhotoUri = uri
            if (shouldShowRequestPermissionRationale(Manifest.permission.WRITE_CONTACTS)) {
                Toast.makeText(
                    this,
                    "Permission needed to save photo to contact",
                    Toast.LENGTH_SHORT
                ).show()
            }
            requestWriteContactsPermissionLauncher.launch(Manifest.permission.WRITE_CONTACTS)
        }
    }
    
    /**
     * Lưu ảnh khi đã có quyền WRITE_CONTACTS
     */
    private fun saveContactPhotoWithPermission(uri: Uri) {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val success = withContext(Dispatchers.IO) {
                    savePhotoToContactsDatabase(uri)
                }
                
                if (success) {
                    Log.d("ContactDetailActivity", "Contact photo saved successfully to database")
                    Toast.makeText(
                        this@ContactDetailActivity,
                        "Photo saved to contact successfully!",
                        Toast.LENGTH_SHORT
                    ).show()
                    
                    // Reload photo URI từ database để đảm bảo đồng bộ
                    val newPhotoUri = withContext(Dispatchers.IO) {
                        getContactPhotoUri(contact.phoneNumber)
                    }
                    contactPhotoUri = newPhotoUri
                    Log.d("ContactDetailActivity", "Reloaded photo URI: $newPhotoUri")
                } else {
                    Log.w("ContactDetailActivity", "Failed to save contact photo to database")
                    Toast.makeText(
                        this@ContactDetailActivity,
                        "Photo updated in app only (not saved to contact)",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                Log.e("ContactDetailActivity", "Error saving contact photo", e)
                Toast.makeText(
                    this@ContactDetailActivity,
                    "Error saving photo to contact",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    
    /**
     * Lưu ảnh vào Contacts Database (chạy trong background thread)
     * Sử dụng RAW_CONTACT_ID để đảm bảo lưu vào đúng account
     */
    private fun savePhotoToContactsDatabase(imageUri: Uri): Boolean {
        try {
            // Bước 1: Tìm RAW_CONTACT_ID từ phone number
            val rawContactId = findRawContactIdByPhoneNumber(contact.phoneNumber)
            if (rawContactId == null) {
                Log.e("ContactDetailActivity", "Cannot find raw contact ID for phone: ${contact.phoneNumber}")
                return false
            }
            
            Log.d("ContactDetailActivity", "Found raw contact ID: $rawContactId for saving photo")
            
            // Bước 2: Đọc ảnh từ URI và convert sang byte array
            val photoBytes = readPhotoFromUri(imageUri)
            if (photoBytes == null) {
                Log.e("ContactDetailActivity", "Failed to read photo from URI")
                return false
            }
            
            // Bước 3: Chuẩn bị values để update
            val values = android.content.ContentValues().apply {
                put(ContactsContract.CommonDataKinds.Photo.PHOTO, photoBytes)
            }
            
            // Bước 4: Kiểm tra xem raw contact đã có photo row chưa
            val photoUri = ContactsContract.Data.CONTENT_URI
            val selection = "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND " +
                    "${ContactsContract.Data.MIMETYPE} = ?"
            val selectionArgs = arrayOf(
                rawContactId.toString(),
                ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE
            )
            
            val cursor = contentResolver.query(
                photoUri,
                arrayOf(ContactsContract.Data._ID),
                selection,
                selectionArgs,
                null
            )
            
            var rowsAffected = 0
            cursor?.use {
                if (it.moveToFirst()) {
                    // Photo row đã tồn tại - update
                    val photoRowId = it.getLong(0)
                    val updateUri = ContentUris.withAppendedId(photoUri, photoRowId)
                    rowsAffected = contentResolver.update(updateUri, values, null, null)
                    Log.d("ContactDetailActivity", "Updated existing photo row: $rowsAffected rows")
                } else {
                    // Photo row chưa tồn tại - insert
                    values.put(ContactsContract.Data.RAW_CONTACT_ID, rawContactId)
                    values.put(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE
                    )
                    
                    val insertUri = contentResolver.insert(photoUri, values)
                    rowsAffected = if (insertUri != null) 1 else 0
                    Log.d("ContactDetailActivity", "Inserted new photo row: $insertUri")
                }
            }
            
            return rowsAffected > 0
            
        } catch (e: SecurityException) {
            Log.e("ContactDetailActivity", "Permission denied to update contact photo", e)
            runOnUiThread {
                Toast.makeText(
                    this,
                    "Permission denied. Cannot save photo to contact.",
                    Toast.LENGTH_SHORT
                ).show()
            }
            return false
        } catch (e: Exception) {
            Log.e("ContactDetailActivity", "Error saving photo to contacts database", e)
            runOnUiThread {
                Toast.makeText(
                    this,
                    "Error saving photo: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
            return false
        }
    }
    
    /**
     * Tìm RAW_CONTACT_ID từ phone number
     * RAW_CONTACT_ID quan trọng để biết lưu vào account nào (Google, Phone, SIM, etc.)
     */
    private fun findRawContactIdByPhoneNumber(phoneNumber: String): Long? {
        try {
            // Chuẩn hóa số điện thoại (loại bỏ khoảng trắng, dấu gạch ngang, v.v.)
            val normalizedPhone = phoneNumber.replace(Regex("[\\s-()]"), "")
            
            // Bước 1: Tìm CONTACT_ID từ phone number
            val lookupUri = ContactsContract.PhoneLookup.CONTENT_FILTER_URI
            val phoneUri = Uri.withAppendedPath(lookupUri, Uri.encode(normalizedPhone))
            
            val lookupProjection = arrayOf(
                ContactsContract.PhoneLookup._ID,
                ContactsContract.PhoneLookup.DISPLAY_NAME
            )
            
            var contactId: Long? = null
            var displayName: String? = null
            
            contentResolver.query(phoneUri, lookupProjection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    contactId = cursor.getLong(0)
                    displayName = cursor.getString(1)
                    Log.d("ContactDetailActivity", "Found contact ID: $contactId for $displayName")
                }
            }
            
            if (contactId == null) {
                Log.w("ContactDetailActivity", "No contact found for phone number: $phoneNumber")
                return null
            }
            
            // Bước 2: Từ CONTACT_ID, tìm RAW_CONTACT_ID
            // Ưu tiên tìm raw contact của Google account hoặc Phone account
            val rawContactProjection = arrayOf(
                ContactsContract.RawContacts._ID,
                ContactsContract.RawContacts.ACCOUNT_TYPE,
                ContactsContract.RawContacts.ACCOUNT_NAME
            )
            
            val rawContactSelection = "${ContactsContract.RawContacts.CONTACT_ID} = ?"
            val rawContactSelectionArgs = arrayOf(contactId.toString())
            
            var rawContactId: Long? = null
            var preferredRawContactId: Long? = null
            
            contentResolver.query(
                ContactsContract.RawContacts.CONTENT_URI,
                rawContactProjection,
                rawContactSelection,
                rawContactSelectionArgs,
                null
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val rawId = cursor.getLong(0)
                    val accountType = cursor.getString(1)
                    val accountName = cursor.getString(2)
                    
                    Log.d("ContactDetailActivity", "Found raw contact: ID=$rawId, Account=$accountType/$accountName")
                    
                    // Lưu raw contact ID đầu tiên
                    if (rawContactId == null) {
                        rawContactId = rawId
                    }
                    
                    // Ưu tiên Google account hoặc Phone account
                    if (accountType == "com.google" || accountType == "com.android.contacts") {
                        preferredRawContactId = rawId
                        Log.d("ContactDetailActivity", "Preferred raw contact found: $rawId ($accountType)")
                    }
                }
            }
            
            // Sử dụng preferred raw contact ID nếu có, nếu không dùng cái đầu tiên
            val finalRawContactId = preferredRawContactId ?: rawContactId
            
            if (finalRawContactId != null) {
                Log.d("ContactDetailActivity", "Using raw contact ID: $finalRawContactId for $displayName")
            } else {
                Log.w("ContactDetailActivity", "No raw contact found for contact ID: $contactId")
            }
            
            return finalRawContactId
            
        } catch (e: Exception) {
            Log.e("ContactDetailActivity", "Error finding raw contact ID", e)
            return null
        }
    }
    
    /**
     * Lấy Photo URI từ Contacts Database
     * Trả về Uri của ảnh contact hoặc null nếu không có
     */
    private fun getContactPhotoUri(phoneNumber: String): Uri? {
        try {
            // Chuẩn hóa số điện thoại
            val normalizedPhone = phoneNumber.replace(Regex("[\\s-()]"), "")
            
            // Bước 1: Tìm CONTACT_ID từ phone number
            val lookupUri = ContactsContract.PhoneLookup.CONTENT_FILTER_URI
            val phoneUri = Uri.withAppendedPath(lookupUri, Uri.encode(normalizedPhone))
            
            val lookupProjection = arrayOf(
                ContactsContract.PhoneLookup._ID,
                ContactsContract.PhoneLookup.PHOTO_URI
            )
            
            contentResolver.query(phoneUri, lookupProjection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val photoUriString = cursor.getString(1)
                    if (!photoUriString.isNullOrEmpty()) {
                        val photoUri = Uri.parse(photoUriString)
                        Log.d("ContactDetailActivity", "Found photo URI: $photoUri for $phoneNumber")
                        return photoUri
                    }
                }
            }
            
            Log.d("ContactDetailActivity", "No photo URI found for phone number: $phoneNumber")
            return null
            
        } catch (e: Exception) {
            Log.e("ContactDetailActivity", "Error getting contact photo URI", e)
            return null
        }
    }
    
    /**
     * Đọc ảnh từ URI và convert sang byte array
     */
    private fun readPhotoFromUri(uri: Uri): ByteArray? {
        var inputStream: InputStream? = null
        try {
            inputStream = contentResolver.openInputStream(uri)
            if (inputStream == null) {
                Log.e("ContactDetailActivity", "Cannot open input stream for URI: $uri")
                return null
            }
            
            // Đọc và decode ảnh
            val options = BitmapFactory.Options().apply {
                // Giới hạn kích thước để tránh ảnh quá lớn trong database
                inSampleSize = 2 // Giảm kích thước xuống 1/2
            }
            
            val bitmap = BitmapFactory.decodeStream(inputStream, null, options)
            inputStream.close()
            
            if (bitmap == null) {
                Log.e("ContactDetailActivity", "Failed to decode bitmap from URI")
                return null
            }
            
            // Resize ảnh về kích thước phù hợp cho contacts database
            // Contacts database khuyến nghị 96x96 cho thumbnail và 256x256 cho photo
            val resizedBitmap = cropAndResizeBitmap(bitmap, 256)
            
            // Convert bitmap sang byte array
            val stream = java.io.ByteArrayOutputStream()
            resizedBitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
            val byteArray = stream.toByteArray()
            
            // Cleanup
            stream.close()
            resizedBitmap.recycle()
            if (resizedBitmap != bitmap) {
                bitmap.recycle()
            }
            
            Log.d("ContactDetailActivity", "Photo byte array size: ${byteArray.size} bytes")
            return byteArray
            
        } catch (e: Exception) {
            Log.e("ContactDetailActivity", "Error reading photo from URI", e)
            return null
        } finally {
            try {
                inputStream?.close()
            } catch (e: Exception) {
                Log.e("ContactDetailActivity", "Error closing input stream", e)
            }
        }
    }
    
    
    companion object {
        const val EXTRA_CONTACT_NAME = "extra_contact_name"
        const val EXTRA_CONTACT_PHONE = "extra_contact_phone"
        const val EXTRA_CONTACT_PHONE_NUMBERS = "extra_contact_phone_numbers"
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
