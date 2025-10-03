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
import com.example.mycall.utils.AvatarUtils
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
    private var favoriteStatusChanged = false
    private var noteChanged = false
    
    // UI Components
    private lateinit var buttonBack: ImageView
    private lateinit var buttonEdit: Button
    private lateinit var imageContactAvatar: ImageView
    private lateinit var imageContactPhotoAvatar: ImageView
    private lateinit var textContactName: TextView
    private lateinit var editTextNote: EditText
    private lateinit var recyclerViewPhoneNumbers: RecyclerView
    private lateinit var phoneNumberAdapter: SimplePhoneNumberAdapter
    
    // CollapsingToolbarLayout components
    private lateinit var appBarLayout: AppBarLayout
    private lateinit var collapsingToolbar: CollapsingToolbarLayout
    private lateinit var layoutContactInfo: LinearLayout
    private lateinit var layoutCompactContactInfo: LinearLayout
    private lateinit var imageCompactAvatar: ImageView
    private lateinit var textCompactName: TextView
    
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
        callOutgoingManager = CallOutgoingManager(this)
        simContactsHelper = SIMContactsHelper(this)
        contactNoteManager = ContactNoteManager(this)
        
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
        
        // Kiểm tra trạng thái favorite từ SIM storage
        val isFavoriteFromSIM = simContactsHelper.isContactFavorite(contactPhone)
        val finalFavoriteStatus = contactFavorite || isFavoriteFromSIM
        
        contact = Contact(
            id = 0, // We don't have the actual ID
            displayName = contactName,
            phoneNumber = contactPhone,
            simId = contactSimId,
            simName = contactSimName,
            email = contactEmail,
            isFavorite = finalFavoriteStatus,
            note = intent.getStringExtra(EXTRA_CONTACT_NOTE),
            isEmergency = intent.getBooleanExtra(EXTRA_CONTACT_EMERGENCY, false),
            isBlocked = intent.getBooleanExtra(EXTRA_CONTACT_BLOCKED, false)
        )
        
        initViews()
        setupRecyclerView()
        setupClickListeners()
        setupCollapsingToolbar()
        setupBackPressedCallback()
        displayContactInfo()
    }
    
    private fun initViews() {
        buttonBack = findViewById(R.id.button_back)
        buttonEdit = findViewById(R.id.button_edit)
        imageContactAvatar = findViewById(R.id.image_contact_avatar)
        imageContactPhotoAvatar = findViewById(R.id.image_contact_photo_avatar)
        textContactName = findViewById(R.id.text_contact_name)
        editTextNote = findViewById(R.id.edit_text_note)
        recyclerViewPhoneNumbers = findViewById(R.id.recycler_view_phone_numbers)
        
        // CollapsingToolbarLayout components
        appBarLayout = findViewById(R.id.app_bar_layout)
        collapsingToolbar = findViewById(R.id.collapsing_toolbar)
        layoutContactInfo = findViewById(R.id.layout_contact_info)
        layoutCompactContactInfo = findViewById(R.id.layout_compact_contact_info)
        imageCompactAvatar = findViewById(R.id.image_compact_avatar)
        textCompactName = findViewById(R.id.text_compact_name)
        
        // Action components
        actionSendMessage = findViewById(R.id.action_send_message)
        actionShareContact = findViewById(R.id.action_share_contact)
        actionAddFavorite = findViewById(R.id.action_add_favorite)
        actionAddEmergency = findViewById(R.id.action_add_emergency)
        actionBlockCaller = findViewById(R.id.action_block_caller)
        textFavoriteAction = findViewById(R.id.text_favorite_action)
    }
    
    private fun setupRecyclerView() {
        recyclerViewPhoneNumbers.layoutManager = LinearLayoutManager(this)
        phoneNumberAdapter = SimplePhoneNumberAdapter(emptyList()) { phoneNumber ->
            // Handle phone number click - make a call
            makeCall(phoneNumber)
        }
        recyclerViewPhoneNumbers.adapter = phoneNumberAdapter
    }
    
    private fun setupClickListeners() {
        buttonBack.setOnClickListener {
            // Trở về trang trước đó
            onBackPressedDispatcher.onBackPressed()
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
                saveContactNoteToDatabase()
            }
        })
    }
    
    private fun setupCollapsingToolbar() {
        // Thiết lập AppBarLayout offset listener để xử lý hiệu ứng chuyển đổi
        appBarLayout.addOnOffsetChangedListener(AppBarLayout.OnOffsetChangedListener { appBarLayout, verticalOffset ->
            val totalScrollRange = appBarLayout.totalScrollRange
            val collapsePercentage = Math.abs(verticalOffset).toFloat() / totalScrollRange.toFloat()
            
            // Kiểm tra trạng thái collapse
            val isCollapsed = Math.abs(verticalOffset) >= totalScrollRange
            
            if (isCollapsed) {
                // Khi toolbar đã pin hoàn toàn, giữ nguyên trạng thái
                layoutContactInfo.alpha = 0f
                layoutCompactContactInfo.alpha = 1f
                layoutCompactContactInfo.visibility = android.view.View.VISIBLE
                layoutContactInfo.scaleX = 0.7f
                layoutContactInfo.scaleY = 0.7f
                
                // Sử dụng translationY để di chuyển layout xuống dưới toolbar
                val actionBarSizePx = (56 * resources.displayMetrics.density).toInt() // Convert dp to px
                layoutContactInfo.translationY = actionBarSizePx.toFloat()
                
                // Action buttons sẽ nằm ngay dưới toolbar khi collapse
                // Không cần thay đổi gì vì chúng đã có app:layout_scrollFlags="scroll|enterAlways"
            } else {
                // Khi đang trong quá trình collapse, áp dụng hiệu ứng mượt mà
                val mainAvatarAlpha = 1f - collapsePercentage
                val compactAvatarAlpha = collapsePercentage
                
                layoutContactInfo.alpha = mainAvatarAlpha
                layoutCompactContactInfo.alpha = compactAvatarAlpha
                
                // Hiển thị/ẩn compact contact info với threshold thấp hơn
                if (collapsePercentage > 0.8f) {
                    layoutCompactContactInfo.visibility = android.view.View.VISIBLE
                    // Animation từ dưới lên
                    val slideUpDistance = 50f * (1f - (collapsePercentage - 0.8f) / 0.2f) // Từ 50dp xuống 0dp
                    layoutCompactContactInfo.translationY = slideUpDistance
                } else {
                    layoutCompactContactInfo.visibility = android.view.View.GONE
                    layoutCompactContactInfo.translationY = 50f // Ẩn ở dưới
                }
                
                // Scale effect cho avatar chính
                val scale = 1f - (collapsePercentage * 0.3f) // Giảm tối đa 30% kích thước
                layoutContactInfo.scaleX = scale
                layoutContactInfo.scaleY = scale
                
                // Sử dụng translationY để di chuyển layout động
                val actionBarSizePx = (56 * resources.displayMetrics.density).toInt() // Convert dp to px
                val baseTranslation = 0f
                val maxTranslation = actionBarSizePx.toFloat()
                layoutContactInfo.translationY = baseTranslation + (collapsePercentage * (maxTranslation - baseTranslation))
            }
        })
    }
    
    private fun displayContactInfo() {
        textContactName.text = contact.displayName
        
        // Set avatar with initials if no photo
        setAvatarWithInitials(contact.displayName)
        
        // Set contact photo avatar with initials
        setContactPhotoAvatarWithInitials(contact.displayName)
        
        // Set compact avatar and name
        setCompactAvatarWithInitials(contact.displayName)
        
        // Load note from Contacts database
        loadContactNote()
        
        // Setup phone numbers RecyclerView
        setupPhoneNumbersRecyclerView()
        
        // Update action text based on current state
        updateActionTexts()
    }
    
    private fun setupPhoneNumbersRecyclerView() {
        // Create list of phone numbers (primary + additional)
        val phoneNumbers = mutableListOf<String>()
        phoneNumbers.add(contact.phoneNumber)
        
        // Add additional phone numbers if available
        // Note: You may need to modify Contact model to store multiple phone numbers
        // For now, we'll just show the primary number
        
        phoneNumberAdapter = SimplePhoneNumberAdapter(phoneNumbers) { phoneNumber ->
            makeCall(phoneNumber)
        }
        recyclerViewPhoneNumbers.adapter = phoneNumberAdapter
    }
    
    private fun makeCall(phoneNumber: String) {
        if (checkCallPermission()) {
            // Kiểm tra có thể thực hiện cuộc gọi không
            if (!callOutgoingManager.canMakeCall()) {
                val error = callOutgoingManager.getCallError()
                Toast.makeText(this, error ?: "Không thể thực hiện cuộc gọi", Toast.LENGTH_LONG).show()
                return
            }
            
            // Luôn hiển thị dialog chọn SIM
            val availableSIMs = simHelper.getAvailableSIMCards()
            val dialog = SIMSelectionDialog(availableSIMs) { selectedSIM ->
                performCall(phoneNumber, selectedSIM, false)
            }
            dialog.show(supportFragmentManager, "sim_selection_phone_number")
        } else {
            requestCallPermission()
        }
    }
    
    private fun setAvatarWithInitials(name: String) {
        AvatarUtils.setAvatarWithInitials(imageContactAvatar, name, 120)
    }
    
    private fun setContactPhotoAvatarWithInitials(name: String) {
        AvatarUtils.setAvatarWithInitials(imageContactPhotoAvatar, name, 40)
    }
    
    private fun setCompactAvatarWithInitials(name: String) {
        AvatarUtils.setAvatarWithInitials(imageCompactAvatar, name, 32)
        textCompactName.text = name
    }
    
    private fun makeCall() {
        if (checkCallPermission()) {
            // Kiểm tra có thể thực hiện cuộc gọi không
            if (!callOutgoingManager.canMakeCall()) {
                val error = callOutgoingManager.getCallError()
                Toast.makeText(this, error ?: "Không thể thực hiện cuộc gọi", Toast.LENGTH_LONG).show()
                return
            }
            
            // Luôn hiển thị dialog chọn SIM
            val availableSIMs = simHelper.getAvailableSIMCards()
            val dialog = SIMSelectionDialog(availableSIMs) { selectedSIM ->
                performCall(contact.phoneNumber, selectedSIM, false)
            }
            dialog.show(supportFragmentManager, "sim_selection_call")
        } else {
            requestCallPermission()
        }
    }
    
    private fun makeVideoCall() {
        if (checkCallPermission()) {
            // Kiểm tra có thể thực hiện cuộc gọi không
            if (!callOutgoingManager.canMakeCall()) {
                val error = callOutgoingManager.getCallError()
                Toast.makeText(this, error ?: "Không thể thực hiện cuộc gọi", Toast.LENGTH_LONG).show()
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
                Toast.makeText(this, "Không thể thực hiện cuộc gọi", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            android.util.Log.e("ContactDetailActivity", "Error making call", e)
            Toast.makeText(this, "Lỗi khi thực hiện cuộc gọi: ${e.message}", Toast.LENGTH_SHORT).show()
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
                
                // Save contact note và notify changes
                runOnUiThread {
                    saveContactNoteToDatabase()
                    notifyFavoritesChange()
                    
                    // Đánh dấu rằng favorite status đã thay đổi
                    favoriteStatusChanged = true
                    
                    val message = if (newFavoriteStatus) {
                        "Đã thêm ${contact.displayName} vào mục ưa thích"
                    } else {
                        "Đã bỏ ${contact.displayName} khỏi mục ưa thích"
                    }
                    Toast.makeText(this@ContactDetailActivity, message, Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                // Nếu có lỗi, rollback UI changes
                runOnUiThread {
                    contact = contact.copy(isFavorite = wasFavorite)
                    updateActionTexts()
                    Toast.makeText(this@ContactDetailActivity, "Lỗi khi cập nhật trạng thái favorite", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }
    
    private fun notifyFavoritesChange() {
        // Send broadcast to notify FavoritesFragment about the change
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
        textFavoriteAction.text = if (contact.isFavorite) "Remove a favorites" else "Add a favorites"
    }
    
    private fun setupBackPressedCallback() {
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Trả về kết quả nếu favorite status hoặc note đã thay đổi
                if (favoriteStatusChanged || noteChanged) {
                    val resultIntent = Intent().apply {
                        putExtra("favorite_changed", favoriteStatusChanged)
                        putExtra("note_changed", noteChanged)
                        putExtra("phone_number", contact.phoneNumber)
                        putExtra("new_favorite_status", contact.isFavorite)
                        putExtra("new_note", contact.note)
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
                
                // Set note in EditText
                editTextNote.setText(note ?: "")
                
                // Update contact object
                contact = contact.copy(note = note)
                
                // Check if contact is synced with Google
                val isGoogleSynced = withContext(Dispatchers.IO) {
                    contactNoteManager.isContactSyncedWithGoogle(contact.id)
                }
                
                if (isGoogleSynced) {
                    Log.d("ContactDetailActivity", "Contact is synced with Google Account")
                }
            } catch (e: Exception) {
                Log.e("ContactDetailActivity", "Error loading contact note", e)
                // Fallback to intent note if database loading fails
                editTextNote.setText(contact.note ?: "")
            }
        }
    }
    
    /**
     * Save contact note to Contacts database
     */
    private fun saveContactNoteToDatabase() {
        val note = editTextNote.text.toString()
        
        // Update contact object immediately for UI consistency
        contact = contact.copy(note = note)
        
        // Save to database in background
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val success = withContext(Dispatchers.IO) {
                    contactNoteManager.saveContactNoteByPhone(contact.phoneNumber, note)
                }
                
                if (success) {
                    noteChanged = true
                    Log.d("ContactDetailActivity", "Note saved successfully to Contacts database")
                    
                    // Check if contact is synced with Google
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
