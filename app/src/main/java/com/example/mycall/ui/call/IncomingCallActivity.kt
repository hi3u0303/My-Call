package com.example.mycall.ui.call

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.Call
import android.util.Log
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Observer
import android.view.WindowManager
import android.os.PowerManager
import android.app.KeyguardManager
import android.content.Context
import com.bumptech.glide.Glide
import com.bumptech.glide.request.RequestOptions
import com.example.mycall.R
import com.example.mycall.call.CallManager
import com.example.mycall.call.CallState
import com.example.mycall.data.sim.SIMHelper
import com.example.mycall.ui.wallpaper.WallpaperManager
import com.example.mycall.utils.AvatarHelper
import com.example.mycall.utils.ContactLookupHelper
import com.example.mycall.receivers.ReminderReceiver
import com.example.mycall.data.ContactInfo
import android.provider.ContactsContract
import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import java.io.InputStream
import androidx.core.content.ContextCompat
import com.example.mycall.fake.FakeCallManager
import com.example.mycall.data.contact.Contact
import com.example.mycall.utils.AnalyticsHelper


class IncomingCallActivity : AppCompatActivity() {
    
    private lateinit var callManager: CallManager
    private lateinit var simHelper: SIMHelper
    private lateinit var avatarHelper: AvatarHelper
    private lateinit var contactLookupHelper: ContactLookupHelper
    private lateinit var fakeCallManager: FakeCallManager
    
    // Lock screen related
    private var wakeLock: PowerManager.WakeLock? = null
    private var keyguardManager: KeyguardManager? = null
    
    // Fake call related
    private var isFakeCall = false
    private var fakeCallContact: Contact? = null
    
    // Các thành phần giao diện người dùng
    private lateinit var contactNameCaller: TextView
    private lateinit var phoneNumberCaller: TextView
    private lateinit var textCallStatus: TextView
    private lateinit var imageAvatar: ImageView
    private lateinit var ivBackground: ImageView
    
    private lateinit var buttonAnswer: ImageButton
    private lateinit var buttonDecline: ImageButton
    
    // Incoming call UI components
    private lateinit var buttonRemindMe: ImageButton
    private lateinit var buttonMessage: ImageButton
    private lateinit var buttonAnswerSlider: ImageButton
    private lateinit var layoutIncomingCall: LinearLayout
    private lateinit var layoutAnswerSlider: android.widget.FrameLayout
    
    private lateinit var layoutActionButtons: LinearLayout
    
    private var callerName: String? = null
    private var callerNumber: String? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Bật hiển thị edge-to-edge
        WindowCompat.setDecorFitsSystemWindows(window, false)
        
        // Thiết lập cho màn hình khóa
        setupLockScreenDisplay()
        
        setContentView(R.layout.activity_incoming_call)
        
        // Thiết lập xử lý system window insets
        setupSystemWindowInsets()
        
        initViews()
        initCallManager()
        initAvatarHelper()
        handleIntent()
        setupClickListeners()
        
        // Chỉ observe call state nếu KHÔNG phải fake call
        if (!isFakeCall) {
            observeCallState()
        }
        
        loadWallpaperBackground()
        
        // Hiển thị iPhone Style UI cho cuộc gọi đến
        showIncomingCallUI()
        
        // Khởi động CallBackgroundService để hiển thị thông báo cuộc gọi đến
        // CHỈ khởi động cho real call, KHÔNG khởi động cho fake call
        if (!isFakeCall) {
            startCallBackgroundService()
        } else {
            Log.d(TAG, "Fake call - CallBackgroundService NOT started")
        }
    }
    
    private fun initViews() {
        contactNameCaller = findViewById(R.id.contact_name_caller)
        phoneNumberCaller = findViewById(R.id.phone_number_caller)
        textCallStatus = findViewById(R.id.text_call_status)
        imageAvatar = findViewById<ImageView>(R.id.image_avatar)
        ivBackground = findViewById<ImageView>(R.id.iv_background)
        
        buttonAnswer = findViewById(R.id.button_answer)
        buttonDecline = findViewById(R.id.button_decline)
        
        // Incoming call UI components
        buttonRemindMe = findViewById(R.id.button_remind_me)
        buttonMessage = findViewById(R.id.button_message)
        buttonAnswerSlider = findViewById(R.id.button_answer_slider)
        layoutIncomingCall = findViewById(R.id.layout_incoming_call)
        layoutAnswerSlider = findViewById(R.id.layout_answer_slider)
        
        layoutActionButtons = findViewById(R.id.layout_action_buttons)
    }
    
    private fun initCallManager() {
        callManager = CallManager.getInstance()
        simHelper = SIMHelper(this)
    }
    
    private fun initAvatarHelper() {
        avatarHelper = AvatarHelper(this)
        contactLookupHelper = ContactLookupHelper(this)
        fakeCallManager = FakeCallManager(this)
    }
    
    private fun handleIntent() {
        val intent = intent
        
        // Lấy thông tin từ intent
        callerName = intent.getStringExtra(EXTRA_CALL_DISPLAY_NAME) ?: intent.getStringExtra("caller_name")
        var rawCallerNumber = intent.getStringExtra(EXTRA_CALL_HANDLE) ?: intent.getStringExtra("caller_number")
        val callState = intent.getIntExtra(EXTRA_CALL_STATE, Call.STATE_NEW)
        val callType = intent.getStringExtra("call_type")
        val action = intent.getStringExtra("action")
        
        // Check if this is a fake call
        isFakeCall = intent.getBooleanExtra(FakeCallManager.EXTRA_FAKE_CALL, false)
        if (isFakeCall) {
            fakeCallContact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(FakeCallManager.EXTRA_FAKE_CALL_CONTACT, Contact::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(FakeCallManager.EXTRA_FAKE_CALL_CONTACT)
            }
            Log.d(TAG, "Fake incoming call detected: ${fakeCallContact?.displayName}")
        }
        
        // Xử lý số điện thoại - loại bỏ "tel:" prefix nếu có
        callerNumber = if (rawCallerNumber?.startsWith("tel:") == true) {
            rawCallerNumber.substring(4) // Loại bỏ "tel:" prefix
        } else {
            rawCallerNumber
        }
        
        Log.d(TAG, "Raw caller number: $rawCallerNumber")
        Log.d(TAG, "Processed caller number: $callerNumber")
        Log.d(TAG, "Caller name: $callerName")
        
        // Xử lý action từ notification
        // Skip nếu là fake call - không gọi callManager
        if (!isFakeCall) {
            when (action) {
                "action_answer" -> {
                    // Trả lời cuộc gọi từ notification
                    callManager.answerCall()
                    Log.d(TAG, "Answer action from notification")
                }
                "action_decline" -> {
                    // Từ chối cuộc gọi từ notification
                    callManager.rejectCall()
                    Log.d(TAG, "Decline action from notification")
                    finish()
                    return
                }
                "open_from_notification" -> {
                    // Mở IncomingCallActivity từ notification - cuộc gọi đến đang đổ chuông
                    Log.d(TAG, "Opening IncomingCallActivity from notification - incoming call is ringing")
                    // Không cần làm gì đặc biệt, chỉ cần hiển thị UI bình thường
                }
            }
        }
        
        // Hiển thị thông tin cuộc gọi (bao gồm cả avatar)
        updateCallerInfo()
        
        // Ẩn/hiện các nút phù hợp
        updateUIForCallState(callState)
    }
    
    private fun setupClickListeners() {
        buttonAnswer.setOnClickListener {
            if (isFakeCall) {
                // Log fake call answered
                AnalyticsHelper.logFakeCallAnswered()
                
                // Fake call - chuyển sang CallActivity
                val intent = Intent(this, CallActivity::class.java).apply {
                    putExtra(EXTRA_CALL_DISPLAY_NAME, callerName)
                    putExtra(EXTRA_CALL_HANDLE, callerNumber)
                    putExtra(EXTRA_CALL_STATE, Call.STATE_ACTIVE)
                    putExtra("call_type", "incoming")
                    putExtra(FakeCallManager.EXTRA_FAKE_CALL, true)
                    putExtra(FakeCallManager.EXTRA_FAKE_CALL_CONTACT, fakeCallContact)
                    
                    // Pass background information from incoming intent
                    getIntent().getStringExtra("background_type")?.let { bgType ->
                        putExtra("background_type", bgType)
                        when (bgType) {
                            "uri" -> getIntent().getStringExtra("background_uri")?.let { putExtra("background_uri", it) }
                            "resource" -> putExtra("background_res", getIntent().getIntExtra("background_res", 0))
                        }
                    }
                }
                startActivity(intent)
                finish()
            } else {
                // Log real call answered
                AnalyticsHelper.logCallAnswered()
                callManager.answerCall()
            }
        }
        
        buttonDecline.setOnClickListener {
            if (isFakeCall) {
                // Fake call - kết thúc fake call
                fakeCallManager.endFakeCall()
                
                // Dừng CallBackgroundService nếu đang chạy
                try {
                    val serviceIntent = Intent(this, com.example.mycall.service.CallBackgroundService::class.java)
                    stopService(serviceIntent)
                    Log.d(TAG, "Fake call declined - CallBackgroundService stopped")
                } catch (e: Exception) {
                    Log.e(TAG, "Error stopping CallBackgroundService", e)
                }
            } else {
                // Log call rejected
                AnalyticsHelper.logCallRejected()
                callManager.rejectCall()
                Log.d(TAG, "Decline button pressed")
                // Navigate to ContactsFragment after declining call
                navigateToContactsFragment()
            }
            finish()
        }
        
        // Incoming call UI listeners
        buttonRemindMe.setOnClickListener {
            showRemindMeDialog()
        }
        
        buttonMessage.setOnClickListener {
            openMessageApp()
        }
        
        buttonAnswerSlider.setOnClickListener {
            // Answer call when slider button is clicked
            if (isFakeCall) {
                // Fake call - chuyển sang CallActivity
                val intent = Intent(this, CallActivity::class.java).apply {
                    putExtra(EXTRA_CALL_DISPLAY_NAME, callerName)
                    putExtra(EXTRA_CALL_HANDLE, callerNumber)
                    putExtra(EXTRA_CALL_STATE, Call.STATE_ACTIVE)
                    putExtra("call_type", "incoming")
                    putExtra(FakeCallManager.EXTRA_FAKE_CALL, true)
                    putExtra(FakeCallManager.EXTRA_FAKE_CALL_CONTACT, fakeCallContact)
                    
                    // Pass background information from incoming intent
                    getIntent().getStringExtra("background_type")?.let { bgType ->
                        putExtra("background_type", bgType)
                        when (bgType) {
                            "uri" -> getIntent().getStringExtra("background_uri")?.let { putExtra("background_uri", it) }
                            "resource" -> putExtra("background_res", getIntent().getIntExtra("background_res", 0))
                        }
                    }
                }
                startActivity(intent)
                finish()
            } else {
                callManager.answerCall()
            }
        }
        
        // Setup answer slider drag functionality - delay to ensure layout is measured
        layoutAnswerSlider.post {
            setupAnswerSliderDrag()
        }
    }
    
    private fun observeCallState() {
        callManager.callState.observe(this, Observer { state ->
            Log.d(TAG, "Call state changed to: $state")
            updateUIForCallState(state)
            
            // Xử lý các trạng thái đặc biệt
            when (state) {
                CallState.DISCONNECTED -> {
                    Log.d(TAG, "Call disconnected - Caller hung up before answer")
                    // Đảm bảo activity được đóng khi cuộc gọi bị ngắt
                    finish()
                }
                CallState.ACTIVE -> {
                    Log.d(TAG, "Incoming call answered - Will transition to CallActivity")
                }
                CallState.RINGING -> {
                    Log.d(TAG, "Incoming call ringing - Notification should be visible")
                }
                else -> {
                    Log.d(TAG, "Call state: $state")
                }
            }
        })
    }
    
    private fun updateUIForCallState(state: CallState) {
        when (state) {
            CallState.RINGING -> {
                textCallStatus.text = if (isFakeCall) "Fake incoming call..." else "Incoming call..."
                // Show iPhone-style incoming call UI
                layoutIncomingCall.visibility = android.view.View.VISIBLE
                layoutActionButtons.visibility = android.view.View.GONE
            }
            CallState.CONNECTING -> {
                textCallStatus.text = if (isFakeCall) "Fake call connecting..." else "Connecting..."
                layoutIncomingCall.visibility = android.view.View.GONE
                layoutActionButtons.visibility = android.view.View.GONE
            }
            CallState.ACTIVE -> {
                // Chuyển sang CallActivity khi đã trả lời
                val intent = Intent(this, CallActivity::class.java).apply {
                    putExtra(EXTRA_CALL_DISPLAY_NAME, callerName)
                    putExtra(EXTRA_CALL_HANDLE, callerNumber)
                    putExtra(EXTRA_CALL_STATE, Call.STATE_ACTIVE)
                    putExtra("call_type", "incoming")
                    if (isFakeCall) {
                        putExtra(FakeCallManager.EXTRA_FAKE_CALL, true)
                        putExtra(FakeCallManager.EXTRA_FAKE_CALL_CONTACT, fakeCallContact)
                        
                        // Truyền thông tin nền từ intent đến
                        getIntent().getStringExtra("background_type")?.let { bgType ->
                            putExtra("background_type", bgType)
                            when (bgType) {
                                "uri" -> getIntent().getStringExtra("background_uri")?.let { putExtra("background_uri", it) }
                                "resource" -> putExtra("background_res", getIntent().getIntExtra("background_res", 0))
                                else -> {}
                            }
                        }
                    }
                }
                startActivity(intent)
                finish()
            }
            CallState.DISCONNECTED -> {
                textCallStatus.text = if (isFakeCall) "Fake call ended" else "Call ended"
                finish()
            }
            CallState.UNKNOWN -> {
                textCallStatus.text = if (isFakeCall) "Fake incoming call..." else "Incoming call..."
                layoutIncomingCall.visibility = android.view.View.VISIBLE
                layoutActionButtons.visibility = android.view.View.GONE
            }
            else -> {
                textCallStatus.text = if (isFakeCall) "Fake incoming call..." else "Incoming call..."
                layoutIncomingCall.visibility = android.view.View.VISIBLE
                layoutActionButtons.visibility = android.view.View.GONE
            }
        }
    }
    
    private fun updateUIForCallState(state: Int) {
        val callState = when (state) {
            Call.STATE_NEW -> CallState.CONNECTING
            Call.STATE_RINGING -> CallState.RINGING
            Call.STATE_CONNECTING -> CallState.CONNECTING
            Call.STATE_ACTIVE -> CallState.ACTIVE
            Call.STATE_HOLDING -> CallState.HOLDING
            Call.STATE_DISCONNECTED -> CallState.DISCONNECTED
            else -> CallState.RINGING // Mặc định hiển thị "Incoming call..." cho cuộc gọi đến
        }
        updateUIForCallState(callState)
    }
    
    override fun onDestroy() {
        // Giải phóng WakeLock
        wakeLock?.let {
            if (it.isHeld) {
                it.release()
                Log.d(TAG, "WakeLock released")
            }
        }
        
        // Nếu là fake call, đảm bảo notification được dismiss
        if (isFakeCall) {
            // Kết thúc fake call và dismiss notification
            fakeCallManager.endFakeCall()
            
            // Dừng CallBackgroundService nếu đang chạy (edge case)
            try {
                val serviceIntent = Intent(this, com.example.mycall.service.CallBackgroundService::class.java)
                stopService(serviceIntent)
                Log.d(TAG, "IncomingCallActivity destroyed - Fake call ended, CallBackgroundService stopped")
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping CallBackgroundService for fake call", e)
            }
            
            Log.d(TAG, "IncomingCallActivity destroyed - Fake call notifications dismissed")
        } else {
            // KHÔNG ẩn notification khi activity bị destroy do người dùng thoát
            // Chỉ ẩn notification khi cuộc gọi thực sự kết thúc (trạng thái DISCONNECTED)
            // Điều này được xử lý trong observeCallState() method
            Log.d(TAG, "IncomingCallActivity destroyed - Notifications remain visible if call is ongoing")
        }
        
        super.onDestroy()
    }
    
    override fun onBackPressed() {
        // Khi người dùng nhấn nút back trong cuộc gọi đến, từ chối cuộc gọi
        Log.d(TAG, "Back button pressed during incoming call - rejecting call")
        
        if (!isFakeCall) {
            callManager.rejectCall()
        } else {
            fakeCallManager.endFakeCall()
            
            // Dừng CallBackgroundService nếu đang chạy
            try {
                val serviceIntent = Intent(this, com.example.mycall.service.CallBackgroundService::class.java)
                stopService(serviceIntent)
                Log.d(TAG, "Fake call rejected via back button - CallBackgroundService stopped")
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping CallBackgroundService", e)
            }
        }
        
        super.onBackPressed() // Call super để tránh lint warning
    }
    
    override fun onPause() {
        super.onPause()
        // Khi activity bị pause, cuộc gọi đến vẫn tiếp tục
        Log.d(TAG, "IncomingCallActivity paused - Incoming call continues")
    }
    
    /**
     * Khởi động CallBackgroundService cho cuộc gọi đến
     */
    private fun startCallBackgroundService() {
        Log.d(TAG, "Starting CallBackgroundService for incoming call...")
        
        val serviceIntent = Intent(this, com.example.mycall.service.CallBackgroundService::class.java).apply {
            putExtra(com.example.mycall.service.CallBackgroundService.EXTRA_CALLER_NAME, callerName)
            putExtra(com.example.mycall.service.CallBackgroundService.EXTRA_CALLER_NUMBER, callerNumber)
            putExtra(com.example.mycall.service.CallBackgroundService.EXTRA_CALL_STATE, Call.STATE_RINGING)
            putExtra(com.example.mycall.service.CallBackgroundService.EXTRA_CALL_TYPE, "incoming")
        }
        
        try {
            val result = startService(serviceIntent)
            Log.d(TAG, "CallBackgroundService start result: $result")
            Log.d(TAG, "CallBackgroundService started for incoming call notification")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start CallBackgroundService", e)
        }
    }
    
    /**
     * Thiết lập hiển thị trên màn hình khóa
     */
    private fun setupLockScreenDisplay() {
        // Thiết lập window flags để hiển thị trên màn hình khóa
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )
        
        // Khởi tạo KeyguardManager
        keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        
        // Tạo và giữ WakeLock để màn hình không tắt
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(
            PowerManager.FULL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
            "MyCall:IncomingCall"
        )
        wakeLock?.acquire(10*60*1000L /*10 minutes*/)
        
        Log.d(TAG, "Lock screen display setup completed")
    }
    
    /**
     * Hiển thị iPhone Style UI cho cuộc gọi đến
     */
    private fun showIncomingCallUI() {
        // Đảm bảo iPhone Style UI được hiển thị
        layoutIncomingCall.visibility = android.view.View.VISIBLE
        layoutActionButtons.visibility = android.view.View.GONE
        
        // Cập nhật trạng thái cuộc gọi
        textCallStatus.text = "Incoming call..."
        
        Log.d(TAG, "iPhone Style incoming call UI displayed")
    }
    
    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        
        // Xử lý intent mới khi activity được khởi động lại từ màn hình khóa
        if (intent != null) {
            handleIntent()
            
            // Đảm bảo iPhone Style UI được hiển thị cho cuộc gọi đến
            showIncomingCallUI()
        }
        
        Log.d(TAG, "onNewIntent called - handling new intent")
    }
    
    override fun onResume() {
        super.onResume()
        
        // Đảm bảo iPhone Style UI được hiển thị khi activity được khôi phục
        showIncomingCallUI()
        
        Log.d(TAG, "onResume called - ensuring proper UI display")
    }
    
    private fun setupSystemWindowInsets() {
        val rootView = findViewById<android.view.ViewGroup>(android.R.id.content)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { view, windowInsets ->
            // Không thêm padding để ảnh nền có thể bao phủ toàn bộ màn hình
            // Chỉ xử lý insets cho các view con nếu cần
            windowInsets
        }
    }
    
    /**
     * Cập nhật thông tin người gọi
     */
    private fun updateCallerInfo() {
        Log.d(TAG, "🔍 UPDATING CALLER INFO")
        Log.d(TAG, "Caller name from intent: $callerName")
        Log.d(TAG, "Caller number: $callerNumber")
        Log.d(TAG, "Is fake call: $isFakeCall")
        
        // Nếu là fake call, dùng thông tin từ fakeCallContact
        val contactInfo = if (isFakeCall && fakeCallContact != null) {
            Log.d(TAG, "📱 Using fake call contact info")
            Log.d(TAG, "  - Name: ${fakeCallContact?.displayName}")
            Log.d(TAG, "  - Photo URI: ${fakeCallContact?.photoUri}")
            ContactInfo(
                name = fakeCallContact?.displayName,
                photoUri = fakeCallContact?.photoUri,
                photoBitmap = null
            )
        } else {
            // Real call - Debug: Hiển thị tất cả contacts để kiểm tra
            contactLookupHelper.debugAllContacts()
            
            // Debug: Kiểm tra trực tiếp với số điện thoại
            Log.d(TAG, "🔍 DEBUG: Testing direct contact lookup for: $callerNumber")
            testDirectContactLookup(callerNumber)
            
            // Tìm kiếm contact từ SIM và hệ thống
            contactLookupHelper.findContactInfo(callerNumber)
        }
        
        Log.d(TAG, "🔍 CONTACT LOOKUP RESULT:")
        Log.d(TAG, "  - Contact name: ${contactInfo.name}")
        Log.d(TAG, "  - Contact photo URI: ${contactInfo.photoUri}")
        Log.d(TAG, "  - Contact photo bitmap: ${contactInfo.photoBitmap != null}")
        
        // Kiểm tra xem có tìm thấy contact trong danh bạ không
        if (contactInfo.name != null && contactInfo.name.isNotEmpty()) {
            // CÓ CONTACT: Hiển thị tên contact và ẩn số điện thoại
            contactNameCaller.text = contactInfo.name
            contactNameCaller.visibility = android.view.View.VISIBLE
            phoneNumberCaller.visibility = android.view.View.GONE
            
            // Cập nhật callerName để sử dụng cho avatar
            callerName = contactInfo.name
            
            Log.d(TAG, "✅ CONTACT FOUND: ${contactInfo.name}")
        } else if (!callerName.isNullOrEmpty() && callerName != callerNumber) {
            // CÓ TÊN TỪ INTENT: Hiển thị tên từ intent và ẩn số điện thoại
            contactNameCaller.text = callerName
            contactNameCaller.visibility = android.view.View.VISIBLE
            phoneNumberCaller.visibility = android.view.View.GONE
            
            Log.d(TAG, "✅ USING INTENT NAME: $callerName")
        } else {
            // KHÔNG CÓ CONTACT: Hiển thị số điện thoại và ẩn tên contact
            contactNameCaller.visibility = android.view.View.GONE
            phoneNumberCaller.text = callerNumber ?: "Unknown number"
            phoneNumberCaller.visibility = android.view.View.VISIBLE
            phoneNumberCaller.textSize = 20f // Kích thước chữ lớn cho số điện thoại
            
            Log.d(TAG, "❌ NO CONTACT FOUND - SHOWING PHONE NUMBER: $callerNumber")
        }
        
        // Cập nhật avatar với thông tin contact từ SIM/hệ thống
        setupAvatarWithContactInfo(contactInfo)
        
        // Cập nhật text trên answer slider
        updateAnswerSliderText(contactInfo.name)
        
        Log.d(TAG, "✅ FINAL RESULT:")
        Log.d(TAG, "  - Contact name: ${contactInfo.name}")
        Log.d(TAG, "  - Phone number: $callerNumber")
        Log.d(TAG, "  - Contact found: ${contactInfo.name != null}")
        Log.d(TAG, "  - Photo URI: ${contactInfo.photoUri}")
        Log.d(TAG, "  - Contact name visibility: ${contactNameCaller.visibility}")
        Log.d(TAG, "  - Phone number visibility: ${phoneNumberCaller.visibility}")
    }
    
    
    /**
     * Thiết lập avatar với thông tin contact
     */
    private fun setupAvatarWithContactInfo(contactInfo: ContactInfo) {
        if (contactInfo.name != null) {
            // CÓ CONTACT: Hiển thị avatar từ contact (photo hoặc generated avatar)
            avatarHelper.setupAvatar(imageAvatar, contactInfo.name, contactInfo.photoUri)
            Log.d(TAG, "✅ SETTING CONTACT AVATAR for: ${contactInfo.name}")
        } else {
            // KHÔNG CÓ CONTACT: Hiển thị avatar mặc định ic_person
            imageAvatar.setImageResource(R.drawable.ic_person)
            Log.d(TAG, "❌ SETTING DEFAULT AVATAR (ic_person)")
        }
    }
    
    /**
     * Cập nhật text trên answer slider
     */
    private fun updateAnswerSliderText(contactName: String?) {
        val answerSliderText = findViewById<TextView>(R.id.text_answer_slider)
        if (answerSliderText != null) {
            if (contactName != null) {
                answerSliderText.text = "Slide to answer $contactName"
            } else {
                answerSliderText.text = "Slide to answer"
            }
        }
    }
    
    /**
     * Hiển thị dialog Remind Me với các tùy chọn thời gian
     */
    private fun showRemindMeDialog() {
        val options = arrayOf(
            "In 1 hour",
            "In 2 hours", 
            "In 4 hours",
            "When I leave",
            "Custom time"
        )
        
        AlertDialog.Builder(this)
            .setTitle("Remind Me")
            .setMessage("When would you like to be reminded to call back?")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> scheduleReminder(60) // 1 hour
                    1 -> scheduleReminder(120) // 2 hours
                    2 -> scheduleReminder(240) // 4 hours
                    3 -> scheduleLocationReminder() // When I leave
                    4 -> showCustomTimeDialog() // Custom time
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    /**
     * Lên lịch nhắc nhở với thời gian cụ thể (phút)
     */
    private fun scheduleReminder(minutes: Int) {
        try {
            // Tạo intent cho alarm
            val intent = android.content.Intent(this, ReminderReceiver::class.java)
            intent.putExtra("caller_name", callerName ?: "Unknown")
            intent.putExtra("caller_number", callerNumber ?: "")
            intent.putExtra("reminder_time", System.currentTimeMillis() + (minutes * 60 * 1000))
            
            val pendingIntent = android.app.PendingIntent.getBroadcast(
                this, 
                System.currentTimeMillis().toInt(), 
                intent, 
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
            
            val alarmManager = getSystemService(android.content.Context.ALARM_SERVICE) as android.app.AlarmManager
            val triggerTime = System.currentTimeMillis() + (minutes * 60 * 1000)
            
            alarmManager.setExact(
                android.app.AlarmManager.RTC_WAKEUP,
                triggerTime,
                pendingIntent
            )
            
            Toast.makeText(this, "Reminder set for $minutes minutes", Toast.LENGTH_SHORT).show()
            
            // Decline call after setting reminder
            callManager.rejectCall()
            // Navigate to ContactsFragment after declining call
            navigateToContactsFragment()
            finish()
            
        } catch (e: Exception) {
            Log.e(TAG, "Error setting reminder", e)
            Toast.makeText(this, "Error setting reminder", Toast.LENGTH_SHORT).show()
        }
    }
    
    /**
     * Lên lịch nhắc nhở khi rời khỏi vị trí hiện tại
     */
    private fun scheduleLocationReminder() {
        // TODO: Implement location-based reminder
        Toast.makeText(this, "Location-based reminder not implemented yet", Toast.LENGTH_SHORT).show()
    }
    
    /**
     * Hiển thị dialog để chọn thời gian tùy chỉnh
     */
    private fun showCustomTimeDialog() {
        val input = android.widget.EditText(this).apply {
            hint = "Enter minutes"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        
        AlertDialog.Builder(this)
            .setTitle("Custom Reminder")
            .setMessage("Enter minutes from now:")
            .setView(input)
            .setPositiveButton("Set") { _, _ ->
                val minutes = input.text.toString().toIntOrNull()
                if (minutes != null && minutes > 0) {
                    scheduleReminder(minutes)
                } else {
                    Toast.makeText(this, "Please enter a valid number", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    /**
     * Mở ứng dụng nhắn tin mặc định
     */
    private fun openMessageApp() {
        try {
            val phoneNumber = callerNumber ?: ""
            if (phoneNumber.isEmpty()) {
                Toast.makeText(this, "No phone number available", Toast.LENGTH_SHORT).show()
                return
            }
            
            // Trước tiên từ chối cuộc gọi và navigate đến ContactsFragment
            callManager.rejectCall()
            navigateToContactsFragment()
            finish()
            
            // Sau đó mở ứng dụng tin nhắn với delay ngắn
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                openMessageAppDelayed(phoneNumber)
            }, 500) // Delay 500ms để đảm bảo navigation hoàn thành
            
        } catch (e: Exception) {
            Log.e(TAG, "Error opening message app", e)
            Toast.makeText(this, "Error opening message app: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    /**
     * Mở ứng dụng tin nhắn với delay (được gọi sau khi đã navigate đến ContactsFragment)
     */
    private fun openMessageAppDelayed(phoneNumber: String) {
        try {
            // Tạo intent để mở ứng dụng tin nhắn với số điện thoại
            val intent = android.content.Intent(android.content.Intent.ACTION_SENDTO).apply {
                data = Uri.parse("sms:$phoneNumber")
                flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            
            // Kiểm tra xem có ứng dụng nào có thể xử lý intent này không
            if (intent.resolveActivity(packageManager) != null) {
                startActivity(intent)
                Log.d(TAG, "Opening message app for number: $phoneNumber")
            } else {
                // Thử phương pháp khác nếu không tìm thấy ứng dụng tin nhắn
                val fallbackIntent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                    data = Uri.parse("sms:$phoneNumber")
                    flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                }
                
                if (fallbackIntent.resolveActivity(packageManager) != null) {
                    startActivity(fallbackIntent)
                    Log.d(TAG, "Opening message app with fallback method for number: $phoneNumber")
                } else {
                    Toast.makeText(this, "No messaging app found on this device", Toast.LENGTH_SHORT).show()
                    Log.w(TAG, "No messaging app found for number: $phoneNumber")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error opening message app delayed", e)
            Toast.makeText(this, "Error opening message app: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    /**
     * Thiết lập chức năng kéo thanh answer slider
     */
    private fun setupAnswerSliderDrag() {
        var startX = 0f
        var isDragging = false
        val sliderWidth = layoutAnswerSlider.width
        val buttonWidth = buttonAnswerSlider.width
        val maxTranslation = (sliderWidth - buttonWidth - 8f) * 0.95f // Giới hạn 95% layout_answer_slider
        
        buttonAnswerSlider.setOnTouchListener { _, event ->
            when (event.action) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    isDragging = true
                    true
                }
                android.view.MotionEvent.ACTION_MOVE -> {
                    if (isDragging) {
                        val deltaX = event.rawX - startX
                        // Giới hạn chặt chẽ trong phạm vi layout
                        val newX = deltaX.coerceIn(0f, maxTranslation)
                        buttonAnswerSlider.translationX = newX
                    }
                    true
                }
                android.view.MotionEvent.ACTION_UP -> {
                    if (isDragging) {
                        val deltaX = event.rawX - startX
                        val threshold = maxTranslation * 0.5f
                        
                        if (deltaX > threshold) {
                            // Answer call when dragged more than 50%
                            if (isFakeCall) {
                                // Fake call - chuyển sang CallActivity
                                val intent = Intent(this@IncomingCallActivity, CallActivity::class.java).apply {
                                    putExtra(EXTRA_CALL_DISPLAY_NAME, callerName)
                                    putExtra(EXTRA_CALL_HANDLE, callerNumber)
                                    putExtra(EXTRA_CALL_STATE, Call.STATE_ACTIVE)
                                    putExtra("call_type", "incoming")
                                    putExtra(FakeCallManager.EXTRA_FAKE_CALL, true)
                                    putExtra(FakeCallManager.EXTRA_FAKE_CALL_CONTACT, fakeCallContact)
                                    
                                    // Pass background information from incoming intent
                                    getIntent().getStringExtra("background_type")?.let { bgType ->
                                        putExtra("background_type", bgType)
                                        when (bgType) {
                                            "uri" -> getIntent().getStringExtra("background_uri")?.let { putExtra("background_uri", it) }
                                            "resource" -> putExtra("background_res", getIntent().getIntExtra("background_res", 0))
                                        }
                                    }
                                }
                                startActivity(intent)
                                finish()
                            } else {
                                // Real call - gọi callManager
                                callManager.answerCall()
                            }
                        } else {
                            // Animation cho button trở về vị trí ban đầu
                            buttonAnswerSlider.animate()
                                .translationX(0f)
                                .setDuration(300)
                                .setInterpolator(android.view.animation.OvershootInterpolator(0.5f))
                                .start()
                        }
                    }
                    isDragging = false
                    true
                }
                else -> false
            }
        }
    }
    
    /**
     * Load wallpaper background từ URL đã lưu
     */
    private fun loadWallpaperBackground() {
        // Check if this is a fake call with custom background
        if (isFakeCall) {
            val backgroundType = intent.getStringExtra("background_type")
            
            when (backgroundType) {
                "uri" -> {
                    // Load background from URI
                    val backgroundUri = intent.getStringExtra("background_uri")
                    if (backgroundUri != null) {
                        try {
                            Glide.with(this)
                                .load(Uri.parse(backgroundUri))
                                .apply(RequestOptions()
                                    .centerCrop()
                                    .error(R.drawable.bg_call))
                                .into(ivBackground)
                            Log.d(TAG, "Fake call background loaded from URI")
                            return
                        } catch (e: Exception) {
                            Log.e(TAG, "Error loading background from URI", e)
                        }
                    }
                }
                "resource" -> {
                    // Load background from resource
                    val backgroundRes = intent.getIntExtra("background_res", 0)
                    if (backgroundRes != 0) {
                        try {
                            Glide.with(this)
                                .load(backgroundRes)
                                .apply(RequestOptions()
                                    .centerCrop()
                                    .error(R.drawable.bg_call))
                                .into(ivBackground)
                            Log.d(TAG, "Fake call background loaded from resource")
                            return
                        } catch (e: Exception) {
                            Log.e(TAG, "Error loading background from resource", e)
                        }
                    }
                }
            }
        }
        
        // Load regular wallpaper for non-fake calls or if fake call background loading failed
        val selectedWallpaper = WallpaperManager.getSelectedWallpaper(this)
        
        if (selectedWallpaper != null) {
            // Lấy drawable resource ID từ tên drawable
            val drawableResId = resources.getIdentifier(
                selectedWallpaper.drawableName,
                "drawable",
                packageName
            )
            
            // Sử dụng Glide để load ảnh từ drawable vào ImageView
            Glide.with(this)
                .load(drawableResId)
                .apply(
                    RequestOptions()
                        .centerCrop()
                        .placeholder(R.drawable.bg_call) // Fallback background
                        .error(R.drawable.bg_call) // Error background
                )
                .into(ivBackground)
            Log.d(TAG, "Wallpaper loaded: ${selectedWallpaper.name}")
            
            // Xử lý màu text dựa trên isDark
            applyTextColorTheme(selectedWallpaper.isDark)
        } else {
            // Sử dụng background mặc định nếu không có wallpaper
            ivBackground.setImageResource(R.drawable.bg_call)
            Log.d(TAG, "No wallpaper selected, using default background")
            
            // Áp dụng theme mặc định (dark theme)
            applyTextColorTheme(true)
        }
    }
    
    /**
     * Áp dụng theme cho cả text và nền activity
     * @param isDark true = nền sáng (sử dụng màu cho nền sáng), false = nền tối (sử dụng màu cho nền tối)
     */
    private fun applyTextColorTheme(isDark: Boolean) {
        val primaryTextColor = if (isDark) {
            ContextCompat.getColor(this, R.color.text_dark_theme_primary)  // Màu cho nền sáng
        } else {
            ContextCompat.getColor(this, R.color.text_light_theme_primary)  // Màu cho nền tối
        }
        
        val secondaryTextColor = if (isDark) {
            ContextCompat.getColor(this, R.color.text_dark_theme_secondary)  // Màu phụ cho nền sáng
        } else {
            ContextCompat.getColor(this, R.color.text_light_theme_secondary)  // Màu phụ cho nền tối
        }
        
        // Áp dụng màu cho các TextView
        contactNameCaller.setTextColor(primaryTextColor)
        phoneNumberCaller.setTextColor(primaryTextColor)
        textCallStatus.setTextColor(secondaryTextColor)
        
        // Áp dụng màu cho tất cả TextView trong layout_incoming_call
        val incomingCallLayout = findViewById<LinearLayout>(R.id.layout_incoming_call)
        applyTextColorToAllTextViews(incomingCallLayout, primaryTextColor)
        
        // Thay đổi nền của activity dựa trên theme
        val rootLayout = findViewById<androidx.constraintlayout.widget.ConstraintLayout>(R.id.root_layout)
        val overlayColor = if (isDark) {
            ContextCompat.getColor(this, R.color.background_dark_theme_overlay)  // Overlay tối cho nền tối

        } else {
            ContextCompat.getColor(this, R.color.background_light_theme_overlay)  // Overlay sáng cho nền sáng
        }
        
        // Áp dụng overlay màu lên root layout
        rootLayout.setBackgroundColor(overlayColor)
        
        Log.d(TAG, "Theme applied: ${if (isDark) "Light Background Theme" else "Dark Background Theme"}")
        Log.d(TAG, "Applied colors - Primary: ${Integer.toHexString(primaryTextColor)}, Secondary: ${Integer.toHexString(secondaryTextColor)}")
    }
    
    /**
     * Áp dụng màu text cho tất cả TextView trong một ViewGroup
     */
    private fun applyTextColorToAllTextViews(viewGroup: android.view.ViewGroup, textColor: Int) {
        for (i in 0 until viewGroup.childCount) {
            val child = viewGroup.getChildAt(i)
            when (child) {
                is TextView -> {
                    child.setTextColor(textColor)
                    Log.d(TAG, "Applied color to TextView: ${child.text}, color: ${Integer.toHexString(textColor)}")
                }
                is android.view.ViewGroup -> {
                    applyTextColorToAllTextViews(child, textColor)
                }
            }
        }
    }
    
    /**
     * Navigate to ContactsFragment after declining call
     */
    private fun navigateToContactsFragment() {
        try {
            // Tạo intent để mở MainActivity và navigate đến ContactsFragment
            val intent = android.content.Intent(this, com.example.mycall.MainActivity::class.java).apply {
                flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or 
                       android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP or
                       android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("navigate_to", "contacts")
            }
            startActivity(intent)
            Log.d(TAG, "Navigating to ContactsFragment after declining call")
        } catch (e: Exception) {
            Log.e(TAG, "Error navigating to ContactsFragment", e)
        }
    }
    
    /**
     * Test method để kiểm tra trực tiếp contact lookup
     */
    private fun testDirectContactLookup(phoneNumber: String?) {
        if (phoneNumber.isNullOrEmpty()) {
            Log.d(TAG, "❌ Phone number is null or empty")
            return
        }
        
        try {
            Log.d(TAG, "🔍 Testing direct contact lookup for: $phoneNumber")
            
            val uri = android.provider.ContactsContract.PhoneLookup.CONTENT_FILTER_URI
            val projection = arrayOf(
                android.provider.ContactsContract.PhoneLookup.DISPLAY_NAME,
                android.provider.ContactsContract.PhoneLookup.PHOTO_URI
            )
            
            val lookupUri = android.net.Uri.withAppendedPath(uri, android.net.Uri.encode(phoneNumber))
            val cursor = contentResolver.query(lookupUri, projection, null, null, null)
            
            cursor?.use {
                Log.d(TAG, "Direct lookup cursor count: ${it.count}")
                if (it.moveToFirst()) {
                    val nameIndex = it.getColumnIndex(android.provider.ContactsContract.PhoneLookup.DISPLAY_NAME)
                    val photoIndex = it.getColumnIndex(android.provider.ContactsContract.PhoneLookup.PHOTO_URI)
                    
                    val name = if (nameIndex >= 0) it.getString(nameIndex) else null
                    val photo = if (photoIndex >= 0) it.getString(photoIndex) else null
                    
                    Log.d(TAG, "✅ Direct lookup found: $name (photo: $photo)")
                } else {
                    Log.d(TAG, "❌ Direct lookup found nothing")
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error in direct contact lookup test: ${e.message}")
        }
    }
    
    companion object {
        const val EXTRA_CALL_STATE = "call_state"
        const val EXTRA_CALL_HANDLE = "call_handle"
        const val EXTRA_CALL_DISPLAY_NAME = "call_display_name"
        
        private const val TAG = "IncomingCallActivity"
    }
}
