package com.example.mycall.ui.contact

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Bundle
import android.text.TextWatcher
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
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
    
    // Các thành phần giao diện người dùng
    private lateinit var buttonBack: ImageView
    private lateinit var buttonEdit: Button
    private lateinit var imageContactAvatar: ImageView
    private lateinit var imageContactPhotoAvatar: ImageView
    private lateinit var textContactName: TextView
    private lateinit var editTextNote: EditText
    private lateinit var recyclerViewPhoneNumbers: RecyclerView
    private lateinit var phoneNumberAdapter: SimplePhoneNumberAdapter
    
    // Các thành phần CollapsingToolbarLayout
    private lateinit var appBarLayout: AppBarLayout
    private lateinit var collapsingToolbar: CollapsingToolbarLayout
    private lateinit var layoutContactInfo: LinearLayout
    private lateinit var layoutCompactContactInfo: LinearLayout
    private lateinit var imageCompactAvatar: ImageView
    private lateinit var textCompactName: TextView
    
    // Các thành phần hành động
    private lateinit var actionSendMessage: LinearLayout
    private lateinit var actionShareContact: LinearLayout
    private lateinit var actionAddFavorite: LinearLayout
    private lateinit var actionAddEmergency: LinearLayout
    private lateinit var actionBlockCaller: LinearLayout
    private lateinit var textFavoriteAction: TextView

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
    
    private fun initViews() {
        buttonBack = findViewById(R.id.button_back)
        buttonEdit = findViewById(R.id.button_edit)
        imageContactAvatar = findViewById(R.id.image_contact_avatar)
        imageContactPhotoAvatar = findViewById(R.id.image_contact_photo_avatar)
        textContactName = findViewById(R.id.text_contact_name)
        editTextNote = findViewById(R.id.edit_text_note)
        recyclerViewPhoneNumbers = findViewById(R.id.recycler_view_phone_numbers)
        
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
        actionAddEmergency = findViewById(R.id.action_add_emergency)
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
                Toast.makeText(this, "Chức năng thanh toán sẽ được thêm sau", Toast.LENGTH_SHORT).show()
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
        
        actionAddEmergency.setOnClickListener {
            toggleEmergency()
        }
        
        actionBlockCaller.setOnClickListener {
            toggleBlock()
        }
        
        // Thêm text watcher cho ghi chú
        editTextNote.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                // Tự động lưu ghi chú khi người dùng gõ
                saveContactNoteToDatabase()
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
        
        // Đặt ảnh đại diện có chữ cái đầu nếu không có ảnh
        setAvatarWithInitials(contact.displayName)
        
        // Đặt ảnh đại diện liên hệ có chữ cái đầu
        setContactPhotoAvatarWithInitials(contact.displayName)
        
        // Đặt tên và ảnh đại diện nhỏ gọn
        setCompactAvatarWithInitials(contact.displayName)
        
        // Tải ghi chú từ cơ sở dữ liệu Danh bạ
        loadContactNote()
        
        // Thiết lập số điện thoại RecyclerView
        setupPhoneNumbersRecyclerView()
        
        // Cập nhật văn bản hành động dựa trên trạng thái hiện tại
        updateActionTexts()
    }
    
    private fun setupPhoneNumbersRecyclerView() {
        // Tạo danh sách số điện thoại (chính + phụ)
        val phoneNumbers = mutableListOf<String>()
        phoneNumbers.add(contact.phoneNumber)

        // Thêm số điện thoại bổ sung nếu có
        // Lưu ý: Bạn có thể cần sửa đổi mô hình Liên hệ để lưu trữ nhiều số điện thoại
        // Hiện tại, chúng tôi sẽ chỉ hiển thị số điện thoại chính
        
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
            // Tạo Intent để mở trang chỉnh sửa contact
            val editIntent = Intent(Intent.ACTION_EDIT).apply {
                data = Uri.withAppendedPath(
                    android.provider.ContactsContract.Contacts.CONTENT_URI,
                    contact.id.toString()
                )
            }
            
            // Kiểm tra xem có app nào có thể xử lý intent này không
            if (editIntent.resolveActivity(packageManager) != null) {
                startActivity(editIntent)
            } else {
                // Fallback: mở app Contacts mặc định
                val contactsIntent = Intent(Intent.ACTION_VIEW).apply {
                    data = Uri.withAppendedPath(
                        android.provider.ContactsContract.Contacts.CONTENT_URI,
                        contact.id.toString()
                    )
                }
                startActivity(contactsIntent)
            }
        } catch (e: Exception) {
            // Nếu có lỗi, hiển thị thông báo
            Toast.makeText(this, "Không thể mở trang chỉnh sửa liên hệ", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun makeCall(phoneNumber: String) {
        if (checkCallPermission()) {
            // Kiểm tra có thể thực hiện cuộc gọi không
            if (!callOutgoingManager.canMakeCall(phoneNumber)) {
                val error = callOutgoingManager.getCallError(phoneNumber)
                Toast.makeText(this, error ?: "Unable to make call", Toast.LENGTH_LONG).show()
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
    
    private fun setAvatarWithInitials(name: String) {
        avatarHelper.setupAvatar(imageContactAvatar, name, null)
    }
    
    private fun setContactPhotoAvatarWithInitials(name: String) {
        avatarHelper.setupAvatar(imageContactPhotoAvatar, name, null)
    }
    
    private fun setCompactAvatarWithInitials(name: String) {
        avatarHelper.setupAvatar(imageCompactAvatar, name, null)
        textCompactName.text = name
    }
    
    private fun makeCall() {
        if (checkCallPermission()) {
            // Kiểm tra có thể thực hiện cuộc gọi không
            if (!callOutgoingManager.canMakeCall(contact.phoneNumber)) {
                val error = callOutgoingManager.getCallError(contact.phoneNumber)
                Toast.makeText(this, error ?: "Unable to make call", Toast.LENGTH_LONG).show()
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
        if (checkCallPermission()) {
            // Kiểm tra có thể thực hiện cuộc gọi không
            if (!callOutgoingManager.canMakeCall(contact.phoneNumber)) {
                val error = callOutgoingManager.getCallError(contact.phoneNumber)
                Toast.makeText(this, error ?: "Unable to make call", Toast.LENGTH_LONG).show()
                return
            }
            
            // Luôn hiển thị dialog chọn SIM
            val availableSIMs = simHelper.getAvailableSIMCards()
            val dialog = SIMSelectionDialog(availableSIMs) { selectedSIM ->
                performCall(contact.phoneNumber, selectedSIM, true)
            }
            dialog.show(supportFragmentManager, "sim_selection_video_call")
        } else {
            requestCallPermission()
        }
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
                // Đồng bộ với SIM storage
                if (newFavoriteStatus) {
                    simContactsHelper.markContactAsFavorite(contact.phoneNumber)
                } else {
                    simContactsHelper.unmarkContactAsFavorite(contact.phoneNumber)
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
            putExtra("is_favorite", contact.isFavorite)
        }
        sendBroadcast(intent)
    }
    
    private fun toggleEmergency() {
        contact = contact.copy(isEmergency = !contact.isEmergency)
        Toast.makeText(this, 
            if (contact.isEmergency) "Added to emergency contacts" else "Removed from emergency contact",
            Toast.LENGTH_SHORT).show()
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
                            Toast.LENGTH_LONG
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
                            Toast.LENGTH_LONG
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
                        Toast.LENGTH_LONG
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
                
                // Đặt ghi chú trong EditText
                editTextNote.setText(note ?: "")
                
                // Cập nhật đối tượng liên hệ
                contact = contact.copy(note = note)
                
                // Kiểm tra xem liên hệ có được đồng bộ với Google không
                val isGoogleSynced = withContext(Dispatchers.IO) {
                    contactNoteManager.isContactSyncedWithGoogle(contact.id)
                }
                
                if (isGoogleSynced) {
                    Log.d("ContactDetailActivity", "Contact is synced with Google Account")
                }
            } catch (e: Exception) {
                Log.e("ContactDetailActivity", "Error loading contact note", e)
                // Quay lại ghi chú từ intent nếu tải cơ sở dữ liệu thất bại
                editTextNote.setText(contact.note ?: "")
            }
        }
    }
    
    /**
     * Save contact note to Contacts database
     */
    private fun saveContactNoteToDatabase() {
        val note = editTextNote.text.toString()
        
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
                    Log.d("ContactDetailActivity", "Note saved successfully to Contacts database")
                    
                    // Kiểm tra xem liên hệ có được đồng bộ với Google không
                    val isGoogleSynced = withContext(Dispatchers.IO) {
                        contactNoteManager.isContactSyncedWithGoogle(contact.id)
                    }
                    
                    if (isGoogleSynced) {
                        Log.d("ContactDetailActivity", "Note will be synced with Google Account")
                    }
                } else {
                    Log.e("ContactDetailActivity", "Failed to save note to Contacts database")
                }
            } catch (e: Exception) {
                Log.e("ContactDetailActivity", "Error saving contact note", e)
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
