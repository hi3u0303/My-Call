package com.example.mycall.ui.call

import android.app.NotificationManager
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
import android.widget.Button
import android.widget.FrameLayout
import android.widget.Toast
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.content.ContextCompat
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
import com.example.mycall.call.AudioRouteManager
import com.example.mycall.call.AudioRoute
import com.example.mycall.utils.SoundManager
import com.example.mycall.utils.VibrationManager
import com.example.mycall.data.sim.SIMHelper
import com.example.mycall.ui.wallpaper.WallpaperManager
import com.example.mycall.utils.AvatarHelper
import com.example.mycall.utils.ContactLookupHelper
import com.example.mycall.receivers.ReminderReceiver
import com.example.mycall.data.ContactInfo
import com.example.mycall.service.CallBackgroundService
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
import com.example.mycall.fake.FakeCallManager
import com.example.mycall.data.contact.Contact


class CallActivity : AppCompatActivity() {
    
    private lateinit var callManager: CallManager
    private lateinit var simHelper: SIMHelper
    private lateinit var audioRouteManager: AudioRouteManager
    private lateinit var avatarHelper: AvatarHelper
    private lateinit var contactLookupHelper: ContactLookupHelper
    private lateinit var soundManager: SoundManager
    private lateinit var vibrationManager: VibrationManager
    private lateinit var fakeCallManager: FakeCallManager
    
    // Lock screen related
    private var wakeLock: PowerManager.WakeLock? = null
    private var keyguardManager: KeyguardManager? = null
    
    // Fake call related
    private var isFakeCall = false
    private var fakeCallContact: Contact? = null
    
    // Fake call local states (không kết nối service)
    private var fakeMuted = false
    private var fakeSpeakerOn = false
    private var fakeHold = false
    
    // Các thành phần giao diện người dùng
    private lateinit var contactNameCaller: TextView
    private lateinit var phoneNumberCaller: TextView
    private lateinit var textCallStatus: TextView
    private lateinit var imageAvatar: ImageView
    private lateinit var ivBackground: ImageView
    
    private lateinit var buttonMute: ImageButton
    private lateinit var buttonSpeaker: ImageButton
    private lateinit var buttonHold: ImageButton
    private lateinit var buttonAdd: ImageButton
    private lateinit var buttonEndCall: ImageButton
    private lateinit var buttonKeypad: ImageButton
    
    private lateinit var layoutCallControlsContainer: LinearLayout
    private lateinit var layoutTopControls: LinearLayout
    private lateinit var layoutBottomControls: LinearLayout
    
    private var keypadDialog: AlertDialog? = null
    
    private var callerName: String? = null
    private var callerNumber: String? = null
    private var callStartTime: Long = 0
    private var callTimer: android.os.CountDownTimer? = null
    private var isInitialIntent = true  // Flag để track lần đầu tiên xử lý Intent
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Bật hiển thị edge-to-edge
        WindowCompat.setDecorFitsSystemWindows(window, false)
        
        // Thiết lập cho màn hình khóa
        setupLockScreenDisplay()
        
        setContentView(R.layout.activity_call)
        
        // Thiết lập xử lý system window insets
        setupSystemWindowInsets()
        
        initViews()
        initCallManager()
        initAvatarHelper()
        isInitialIntent = true  // Đánh dấu đây là lần đầu xử lý Intent
        handleIntent()
        setupClickListeners()
        
        // Chỉ observe call state nếu KHÔNG phải fake call
        if (!isFakeCall) {
            observeCallState()
        } else {
            // Fake call - setup initial UI
            updateUIForFakeCall()
        }
        
        loadWallpaperBackground()
    }
    
    private fun initViews() {
        contactNameCaller = findViewById(R.id.contact_name_caller)
        phoneNumberCaller = findViewById(R.id.phone_number_caller)
        textCallStatus = findViewById(R.id.text_call_status)
        imageAvatar = findViewById<ImageView>(R.id.image_avatar)
        ivBackground = findViewById<ImageView>(R.id.iv_background)
        
        buttonMute = findViewById(R.id.button_mute)
        buttonSpeaker = findViewById(R.id.button_speaker)
        buttonHold = findViewById(R.id.button_hold)
        buttonAdd = findViewById(R.id.button_add)
        buttonEndCall = findViewById(R.id.button_end_call)
        buttonKeypad = findViewById(R.id.button_keypad)
        
        layoutCallControlsContainer = findViewById(R.id.layout_call_controls_container)
        layoutTopControls = findViewById(R.id.layout_top_controls)
        layoutBottomControls = findViewById(R.id.layout_bottom_controls)
    }
    
    private fun initCallManager() {
        callManager = CallManager.getInstance()
        simHelper = SIMHelper(this)
        
        // Lấy AudioRouteManager từ CallManager (đã được tạo trong CallService)
        audioRouteManager = callManager.getAudioRouteManager() ?: AudioRouteManager(this)
    }
    
    private fun initAvatarHelper() {
        avatarHelper = AvatarHelper(this)
        contactLookupHelper = ContactLookupHelper(this)
        soundManager = SoundManager.getInstance(this)
        vibrationManager = VibrationManager.getInstance(this)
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
            Log.d(TAG, "Fake call detected: ${fakeCallContact?.displayName}")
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
        Log.d(TAG, "handleIntent - isInitialIntent: $isInitialIntent, callState: $callState")
        
        // This activity handles outgoing calls only
        
        // Xử lý action từ notification
        when (action) {
            "action_end_call" -> {
                // Kết thúc cuộc gọi từ notification
                callManager.endCall()
                // KHÔNG ẩn notification ngay lập tức
                // Notification sẽ được ẩn khi cuộc gọi chuyển sang trạng thái DISCONNECTED
                // CallBackgroundService sẽ tự động dừng và ẩn thông báo
                Log.d(TAG, "End call action from notification - Call will end, CallBackgroundService will hide notification when disconnected")
                finish()
                return
            }
            "open_from_notification" -> {
                // Mở CallActivity từ notification - cuộc gọi đang diễn ra
                Log.d(TAG, "Opening CallActivity from notification - call is ongoing")
                // Không cần làm gì đặc biệt, chỉ cần hiển thị UI bình thường
            }
        }
        
        // Hiển thị thông tin cuộc gọi (bao gồm cả avatar)
        updateCallerInfo()
        
        // Khởi động CallBackgroundService để hiển thị thông báo cuộc gọi
        // Chỉ khởi động nếu chưa có service đang chạy và không phải fake call
        if (!isFakeCall && !isCallBackgroundServiceRunning()) {
            startCallBackgroundService()
        }
        
        // CHỈ update UI state từ Intent nếu là lần đầu tiên (onCreate)
        // onNewIntent sẽ dựa vào LiveData observer để update UI
        if (isInitialIntent) {
            Log.d(TAG, "Initial intent - updating UI from intent state: $callState")
            updateUIForCallState(callState)
        } else {
            Log.d(TAG, "onNewIntent - skipping UI update from intent, relying on LiveData observer")
            // Chỉ update thông tin caller, không update state UI
            // LiveData observer sẽ tự động update UI khi state thay đổi
        }
    }
    
    private fun setupClickListeners() {
        
        // 1. button_mute: Bật/tắt microphone
        buttonMute.setOnClickListener {
            // Rung khi nhấn nút mute
            vibrationManager.vibrateButtonClick()
            
            if (isFakeCall) {
                // Fake call - chỉ toggle local state
                fakeMuted = !fakeMuted
                buttonMute.isSelected = fakeMuted
                updateButtonTint(buttonMute, fakeMuted)
            } else {
                // Real call - gọi audioRouteManager
                val success = audioRouteManager.toggleMute()
                if (success) {
                    val isMuted = audioRouteManager.isMuted.value ?: false
                    buttonMute.isSelected = isMuted
                    updateButtonTint(buttonMute, isMuted)
                }
            }
        }
        
        // 2. button_speaker: Chuyển đổi giữa tai nghe và loa ngoài
        buttonSpeaker.setOnClickListener {
            // Rung khi nhấn nút speaker
            vibrationManager.vibrateButtonClick()
            
            if (isFakeCall) {
                // Fake call - chỉ toggle local state
                fakeSpeakerOn = !fakeSpeakerOn
                buttonSpeaker.isSelected = fakeSpeakerOn
                updateButtonTint(buttonSpeaker, fakeSpeakerOn)
            } else {
                // Real call - gọi audioRouteManager
                Log.d(TAG, "Speaker button clicked")
                val success = audioRouteManager.toggleSpeaker()
                Log.d(TAG, "Toggle speaker result: $success")
                
                if (success) {
                    val currentRoute = audioRouteManager.currentAudioRoute.value
                    val isSpeakerOn = currentRoute == AudioRoute.SPEAKER
                    buttonSpeaker.isSelected = isSpeakerOn
                    updateButtonTint(buttonSpeaker, isSpeakerOn)
                }
            }
        }
        
        // 3. button_hold: Pause/resume call for the other party
        buttonHold.setOnClickListener {
            // Rung khi nhấn nút hold
            vibrationManager.vibrateButtonClick()
            
            if (isFakeCall) {
                // Fake call - chỉ toggle local state
                fakeHold = !fakeHold
                buttonHold.isSelected = fakeHold
                updateButtonTint(buttonHold, fakeHold)
            } else {
                // Real call - gọi callManager
                val isCurrentlyHold = callManager.isHold.value ?: false
                if (isCurrentlyHold) {
                    callManager.unholdCall()
                    buttonHold.isSelected = false
                    updateButtonTint(buttonHold, false)
                } else {
                    callManager.holdCall()
                    buttonHold.isSelected = true
                    updateButtonTint(buttonHold, true)
                }
            }
        }
        
        // 4. button_add: Mở trang thêm contact mặc định của hệ thống
        buttonAdd.setOnClickListener {
            // Rung khi nhấn nút add
            vibrationManager.vibrateButtonClick()
            openAddContactPage()
        }
        
        buttonEndCall.setOnClickListener {
            // Rung khi nhấn nút end call
            vibrationManager.vibrateImportantButton()
            
        if (isFakeCall) {
            // Reset trạng thái button_hold cho fake call
            buttonHold.isSelected = false
            updateButtonTint(buttonHold, false)
            
            // Kết thúc fake call
            fakeCallManager.endFakeCall()
            
            // Dừng CallBackgroundService nếu đang chạy
            try {
                val serviceIntent = Intent(this, CallBackgroundService::class.java)
                stopService(serviceIntent)
                Log.d(TAG, "Fake call ended - CallBackgroundService stopped")
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping CallBackgroundService", e)
            }
        } else {
                callManager.endCall()
                // KHÔNG ẩn notification ngay lập tức
                // Notification sẽ được ẩn khi cuộc gọi chuyển sang trạng thái DISCONNECTED
                // CallBackgroundService sẽ tự động dừng và ẩn thông báo
                Log.d(TAG, "End call button pressed - Call will end, CallBackgroundService will hide notification when disconnected")
            }
            finish()
        }
        
        // 5. button_keypad: Show DTMF keypad for tone input
        buttonKeypad.setOnClickListener {
            // Rung khi nhấn nút keypad
            vibrationManager.vibrateButtonClick()
            showKeypadDialog()
        }
        
    }
    
    private fun observeCallState() {
        callManager.callState.observe(this, Observer { state ->
            updateUIForCallState(state)
        })
        
        callManager.isMuted.observe(this, Observer { isMuted ->
            buttonMute.alpha = 1.0f // Không có alpha khi mute
            buttonMute.isSelected = isMuted
            updateButtonTint(buttonMute, isMuted)
        })
        
        audioRouteManager.currentAudioRoute.observe(this, Observer { audioRoute ->
            // Cập nhật UI dựa trên audio route hiện tại
            when (audioRoute) {
                AudioRoute.SPEAKER -> {
                    buttonSpeaker.alpha = 1.0f
                    buttonSpeaker.setImageResource(R.drawable.ic_speaker)
                    buttonSpeaker.isSelected = true
                    updateButtonTint(buttonSpeaker, true)
                }
                AudioRoute.BLUETOOTH -> {
                    buttonSpeaker.alpha = 1.0f
                    buttonSpeaker.setImageResource(R.drawable.ic_btn_call) // TODO: Thêm icon Bluetooth
                    buttonSpeaker.isSelected = true
                    updateButtonTint(buttonSpeaker, true)
                }
                AudioRoute.WIRED_HEADSET -> {
                    buttonSpeaker.alpha = 1.0f
                    buttonSpeaker.setImageResource(R.drawable.ic_btn_call) // TODO: Thêm icon headset
                    buttonSpeaker.isSelected = true
                    updateButtonTint(buttonSpeaker, true)
                }
                else -> {
                    buttonSpeaker.alpha = 1.0f
                    buttonSpeaker.setImageResource(R.drawable.ic_speaker)
                    buttonSpeaker.isSelected = false
                    updateButtonTint(buttonSpeaker, false)
                }
            }
        })
        
        // Observe mute state from AudioRouteManager
        audioRouteManager.isMuted.observe(this, Observer { isMuted ->
            buttonMute.alpha = 1.0f // Không có alpha khi mute
        })
        
        callManager.isHold.observe(this, Observer { isHold ->
            buttonHold.alpha = 1.0f // Không có alpha khi hold
            buttonHold.isSelected = isHold
            updateButtonTint(buttonHold, isHold)
        })
        
        // Ẩn notification CHỈ khi cuộc gọi thực sự kết thúc
        callManager.callState.observe(this, Observer { state ->
            when (state) {
                CallState.DISCONNECTED -> {
                    Log.d(TAG, "Call ended")
                    
                    // Dừng CallBackgroundService nếu đang chạy
                    try {
                        val serviceIntent = Intent(this, CallBackgroundService::class.java)
                        stopService(serviceIntent)
                        Log.d(TAG, "CallBackgroundService stopped")
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to stop CallBackgroundService", e)
                    }
                }
                else -> {
                    // Xử lý các trạng thái khác (IDLE, UNKNOWN, NEW, CONNECTING, HOLDING)
                    // KHÔNG ẩn notification trong các trạng thái này
                    Log.d(TAG, "Call state: $state - Notifications remain visible")
                }
            }
        })
    }
    
    private fun updateUIForCallState(state: CallState) {
        when (state) {
            CallState.CONNECTING -> {
                textCallStatus.text = if (isFakeCall) "Fake call connecting..." else "Connecting..."
                layoutCallControlsContainer.visibility = android.view.View.VISIBLE
            }
            CallState.DIALING -> {
                // Cuộc gọi đi đang đổ chuông - KHÔNG bắt đầu timer
                textCallStatus.text = if (isFakeCall) "Fake call ringing..." else "Calling..."
                layoutCallControlsContainer.visibility = android.view.View.VISIBLE
                // Quan trọng: KHÔNG gọi startCallTimer() ở đây
            }
            CallState.ACTIVE -> {
                // Chỉ bắt đầu timer nếu chưa được khởi tạo (tránh reset timer khi state thay đổi)
                if (callStartTime == 0L) {
                    Log.d(TAG, "Starting call timer for ACTIVE state")
                    startCallTimer()
                } else {
                    Log.d(TAG, "Call timer already running, skipping restart")
                }
                layoutCallControlsContainer.visibility = android.view.View.VISIBLE
            }
            CallState.HOLDING -> {
                textCallStatus.text = if (isFakeCall) "Fake call paused" else "Pause"
                stopCallTimer()
                layoutCallControlsContainer.visibility = android.view.View.VISIBLE
            }
            CallState.DISCONNECTED -> {
                textCallStatus.text = if (isFakeCall) "Fake call ended" else "Call ended"
                stopCallTimer()
                
                // Reset trạng thái button_hold khi cuộc gọi kết thúc
                buttonHold.isSelected = false
                updateButtonTint(buttonHold, false)
                
                finish()
            }
            CallState.UNKNOWN -> {
                textCallStatus.text = if (isFakeCall) "Fake call connecting..." else "Connecting..."
                layoutCallControlsContainer.visibility = android.view.View.VISIBLE
            }
            else -> {
                textCallStatus.text = if (isFakeCall) "Fake call connecting..." else "Connecting..."
                layoutCallControlsContainer.visibility = android.view.View.VISIBLE
            }
        }
    }
    
    private fun updateUIForCallState(state: Int) {
        val callState = when (state) {
            Call.STATE_NEW -> CallState.CONNECTING
            Call.STATE_CONNECTING -> CallState.CONNECTING
            Call.STATE_DIALING -> CallState.DIALING
            Call.STATE_ACTIVE -> CallState.ACTIVE
            Call.STATE_HOLDING -> CallState.HOLDING
            Call.STATE_DISCONNECTED -> CallState.DISCONNECTED
            else -> CallState.CONNECTING // Mặc định hiển thị "Connecting..." thay vì UNKNOWN
        }
        Log.d(TAG, "updateUIForCallState: Android state=$state -> App state=$callState")
        updateUIForCallState(callState)
    }
    
    /**
     * Setup UI cho fake call (không kết nối service)
     */
    private fun updateUIForFakeCall() {
        // Hiển thị trạng thái fake call
        textCallStatus.text = "Fake call active"
        
        // Show call controls
        layoutCallControlsContainer.visibility = android.view.View.VISIBLE
        
        // Bắt đầu call timer
        startCallTimer()
        
        // Setup initial button states
        buttonMute.isSelected = false
        buttonSpeaker.isSelected = false
        buttonHold.isSelected = false
        
        updateButtonTint(buttonMute, false)
        updateButtonTint(buttonSpeaker, false)
        updateButtonTint(buttonHold, false)
        
        Log.d(TAG, "Fake call UI initialized - all controls working without service connection")
    }
    
    /**
     * Mở trang edit contact hoặc thêm contact mặc định của hệ thống
     * Cuộc gọi vẫn tiếp tục diễn ra trong background
     */
    private fun openAddContactPage() {
        try {
            // Tìm contact URI dựa trên số điện thoại
            val contactUri = findContactUriByPhoneNumber(callerNumber)
            
            val intent = if (contactUri != null) {
                // Contact đã tồn tại → Mở trang edit contact
                Log.d(TAG, "Contact found, opening edit page for URI: $contactUri")
                Intent(Intent.ACTION_EDIT).apply {
                    data = contactUri
                }
            } else {
                // Contact chưa tồn tại → Mở trang thêm contact mới
                Log.d(TAG, "Contact not found, opening add new contact page")
                Intent(Intent.ACTION_INSERT).apply {
                    type = ContactsContract.Contacts.CONTENT_TYPE
                    
                    // Pre-fill số điện thoại hiện tại nếu có
                    if (!callerNumber.isNullOrEmpty()) {
                        putExtra(ContactsContract.Intents.Insert.PHONE, callerNumber)
                    }
                    
                    // Pre-fill tên nếu có (từ SIM hoặc caller ID)
                    if (!callerName.isNullOrEmpty() && callerName != callerNumber) {
                        putExtra(ContactsContract.Intents.Insert.NAME, callerName)
                    }
                }
            }
            
            // Không dùng FLAG_ACTIVITY_NEW_TASK để activity CallActivity vẫn ở trong stack
            // Khi người dùng hoàn tất edit/add contact, họ sẽ quay lại màn hình cuộc gọi
            
            // Kiểm tra xem có ứng dụng nào có thể xử lý Intent này không
            if (intent.resolveActivity(packageManager) != null) {
                startActivity(intent)
                Log.d(TAG, "Opened contact page - Call continues in background")
            } else {
                Log.w(TAG, "No app found to handle contact intent")
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error opening contact page", e)
        }
    }
    
    /**
     * Tìm URI của contact dựa trên số điện thoại
     * @return URI của contact nếu tìm thấy, null nếu không tìm thấy
     */
    private fun findContactUriByPhoneNumber(phoneNumber: String?): Uri? {
        if (phoneNumber.isNullOrEmpty()) {
            return null
        }
        
        try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(phoneNumber)
            )
            
            val projection = arrayOf(ContactsContract.PhoneLookup._ID)
            
            contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val contactId = cursor.getLong(cursor.getColumnIndexOrThrow(ContactsContract.PhoneLookup._ID))
                    val contactUri = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_URI, contactId.toString())
                    Log.d(TAG, "Found contact ID: $contactId for phone: $phoneNumber")
                    return contactUri
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error finding contact by phone number", e)
        }
        
        return null
    }
    
    /**
     * Hiển thị bàn phím DTMF
     */
    private fun showKeypadDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_keypad, null)
        val hideButton = dialogView.findViewById<Button>(R.id.btn_keypad_hide)
        val endCallButton = dialogView.findViewById<ImageButton>(R.id.button_end_call)
        
        var currentInput = ""
        
        // Setup number buttons with proper IDs from the layout
        val numberButtons = listOf(
            dialogView.findViewById<android.widget.FrameLayout>(R.id.btn_keypad_0),
            dialogView.findViewById<android.widget.FrameLayout>(R.id.btn_keypad_1),
            dialogView.findViewById<android.widget.FrameLayout>(R.id.btn_keypad_2),
            dialogView.findViewById<android.widget.FrameLayout>(R.id.btn_keypad_3),
            dialogView.findViewById<android.widget.FrameLayout>(R.id.btn_keypad_4),
            dialogView.findViewById<android.widget.FrameLayout>(R.id.btn_keypad_5),
            dialogView.findViewById<android.widget.FrameLayout>(R.id.btn_keypad_6),
            dialogView.findViewById<android.widget.FrameLayout>(R.id.btn_keypad_7),
            dialogView.findViewById<android.widget.FrameLayout>(R.id.btn_keypad_8),
            dialogView.findViewById<android.widget.FrameLayout>(R.id.btn_keypad_9),
            dialogView.findViewById<android.widget.FrameLayout>(R.id.btn_keypad_star),
            dialogView.findViewById<android.widget.FrameLayout>(R.id.btn_keypad_hash)
        )
        
        numberButtons.forEachIndexed { index, button ->
            button.setOnClickListener {
                // Phát âm thanh click và rung cho nút keypad
                soundManager.playKeyClickSound()
                vibrationManager.vibrateButtonClick()
                
                val digit = when (index) {
                    0 -> "0"
                    1 -> "1"
                    2 -> "2"
                    3 -> "3"
                    4 -> "4"
                    5 -> "5"
                    6 -> "6"
                    7 -> "7"
                    8 -> "8"
                    9 -> "9"
                    10 -> "*"
                    11 -> "#"
                    else -> ""
                }
                currentInput += digit
                
                // Send DTMF tone to the other party
                val success = callManager.sendDtmf(digit)
                if (success) {
                    Log.d(TAG, "DTMF tone sent successfully: $digit")
                    // Phát âm thanh phản hồi cho người dùng
                    soundManager.playKeyClickSound()
                    // Rung nhẹ để phản hồi xúc giác
                    vibrationManager.vibrateButtonClick()
                } else {
                    Log.w(TAG, "Failed to send DTMF tone: $digit")
                    // Vẫn phát âm thanh phản hồi cho người dùng
                    soundManager.playKeyClickSound()
                    vibrationManager.vibrateButtonClick()
                }
            }
        }
        
        hideButton.setOnClickListener {
            // Phát âm thanh click và rung cho nút hide
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
            
            // Add fade out animation before dismissing
            keypadDialog?.window?.decorView?.animate()
                ?.alpha(0f)
                ?.setDuration(200)
                ?.withEndAction {
                    // Show call controls container and dismiss dialog
                    layoutCallControlsContainer.visibility = View.VISIBLE
                    keypadDialog?.dismiss()
                }
                ?.start()
        }
        
        
        // Xử lý nút end call trong dialog keypad
        endCallButton.setOnClickListener {
            // Rung khi nhấn nút end call
            vibrationManager.vibrateImportantButton()
            callManager.endCall()
            // KHÔNG ẩn notification ngay lập tức
            // Notification sẽ được ẩn khi cuộc gọi chuyển sang trạng thái DISCONNECTED
            // CallBackgroundService sẽ tự động dừng và ẩn thông báo
            Log.d(TAG, "End call button pressed from keypad dialog - Call will end, CallBackgroundService will hide notification when disconnected")
            // Đóng dialog trước khi finish activity
            keypadDialog?.dismiss()
            finish()
        }
        
        keypadDialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(true)
            .create()
        
        // Set transparent background for the dialog
        keypadDialog?.window?.setBackgroundDrawableResource(android.R.color.transparent)
        
        // Hide call controls container when showing keypad
        layoutCallControlsContainer.visibility = View.GONE
        
        // Set up dialog dismiss listener to show call controls again
        keypadDialog?.setOnDismissListener {
            layoutCallControlsContainer.visibility = View.VISIBLE
        }
        
        // Override cancel behavior to add fade out animation
        keypadDialog?.setOnCancelListener {
            keypadDialog?.window?.decorView?.animate()
                ?.alpha(0f)
                ?.setDuration(200)
                ?.withEndAction {
                    layoutCallControlsContainer.visibility = View.VISIBLE
                }
                ?.start()
        }
        
        keypadDialog?.show()
        
        // Add fade in animation for dialog
        keypadDialog?.window?.decorView?.alpha = 0f
        keypadDialog?.window?.decorView?.animate()
            ?.alpha(1f)
            ?.setDuration(300)
            ?.start()
    }
    
    override fun onDestroy() {
        keypadDialog?.dismiss()
        stopCallTimer()
        
        // Giải phóng WakeLock
        wakeLock?.let {
            if (it.isHeld) {
                it.release()
                Log.d(TAG, "WakeLock released")
            }
        }
        
        // Reset trạng thái button_hold khi activity bị destroy
        buttonHold.isSelected = false
        updateButtonTint(buttonHold, false)
        
        // Nếu là fake call, đảm bảo notification được dismiss
        if (isFakeCall) {
            // Kết thúc fake call và dismiss notification
            fakeCallManager.endFakeCall()
            
            // Dừng CallBackgroundService nếu đang chạy (edge case)
            try {
                val serviceIntent = Intent(this, CallBackgroundService::class.java)
                stopService(serviceIntent)
                Log.d(TAG, "CallActivity destroyed - Fake call ended, CallBackgroundService stopped")
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping CallBackgroundService for fake call", e)
            }
            
            Log.d(TAG, "CallActivity destroyed - Fake call notifications dismissed")
        } else {
            // KHÔNG ẩn notification khi activity bị destroy do người dùng thoát
            // Chỉ ẩn notification khi cuộc gọi thực sự kết thúc (trạng thái DISCONNECTED)
            // Điều này được xử lý trong observeCallState() method
            // CallBackgroundService sẽ tiếp tục chạy và hiển thị thông báo
            Log.d(TAG, "CallActivity destroyed - CallBackgroundService continues running with notification")
        }
        
        super.onDestroy()
    }
    
    override fun onBackPressed() {
        // Reset trạng thái button_hold khi nhấn back
        buttonHold.isSelected = false
        updateButtonTint(buttonHold, false)
        
        if (isFakeCall) {
            // Fake call - kết thúc fake call khi nhấn back
            Log.d(TAG, "Back button pressed during fake call - ending fake call")
            fakeCallManager.endFakeCall()
            
            // Dừng CallBackgroundService nếu đang chạy
            try {
                val serviceIntent = Intent(this, CallBackgroundService::class.java)
                stopService(serviceIntent)
                Log.d(TAG, "Fake call ended via back button - CallBackgroundService stopped")
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping CallBackgroundService", e)
            }
        } else {
            // Real call - không kết thúc cuộc gọi
            // Chỉ ẩn activity và quay lại fragment trước đó, cuộc gọi vẫn tiếp tục với notification
            Log.d(TAG, "Back button pressed - Activity will be hidden, call continues with notification")
            
            // Cuộc gọi vẫn tiếp tục với notification
            // CallBackgroundService sẽ duy trì cuộc gọi
        }
        
        super.onBackPressed() // Call super để xử lý back navigation và tránh lint warning
    }
    
    override fun onPause() {
        super.onPause()
        // Khi activity bị pause (người dùng chuyển sang app khác), cuộc gọi vẫn tiếp tục
        Log.d(TAG, "CallActivity paused - Call continues with notification")
    }
    
    /**
     * Cập nhật tint color và icon cho button dựa trên trạng thái selection
     * Selected: nền #EBEDF0, icon đen
     * Unselected: nền #5F6062, icon trắng
     */
    private fun updateButtonTint(button: ImageButton, isSelected: Boolean) {
        when (button.id) {
            R.id.button_speaker -> {
                if (isSelected) {
                    button.setImageResource(R.drawable.ic_speaker)
                    button.setColorFilter(android.graphics.Color.BLACK)
                } else {
                    button.setImageResource(R.drawable.ic_speaker)
                    button.setColorFilter(android.graphics.Color.WHITE)
                }
            }
            R.id.button_mute -> {
                if (isSelected) {
                    button.setImageResource(R.drawable.ic_mic)
                    button.setColorFilter(android.graphics.Color.BLACK)
                } else {
                    button.setImageResource(R.drawable.ic_mic)
                    button.setColorFilter(android.graphics.Color.WHITE)
                }
            }
            R.id.button_hold -> {
                if (isSelected) {
                    button.setImageResource(R.drawable.ic_pause)
                    button.setColorFilter(android.graphics.Color.BLACK)
                } else {
                    button.setImageResource(R.drawable.ic_pause)
                    button.setColorFilter(android.graphics.Color.WHITE)
                }
            }
            R.id.button_add -> {
                if (isSelected) {
                    button.setImageResource(R.drawable.ic_person_add)
                    button.setColorFilter(android.graphics.Color.BLACK)
                } else {
                    button.setImageResource(R.drawable.ic_person_add)
                    button.setColorFilter(android.graphics.Color.WHITE)
                }
            }
            R.id.button_keypad -> {
                if (isSelected) {
                    button.setImageResource(R.drawable.ic_keypad_selected)
                    button.setColorFilter(android.graphics.Color.BLACK)
                } else {
                    button.setImageResource(R.drawable.ic_keypad)
                    button.setColorFilter(android.graphics.Color.WHITE)
                }
            }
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
    
    
    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        
        isInitialIntent = false  // Đây KHÔNG phải lần đầu - dựa vào LiveData thay vì Intent
        
        // Xử lý intent mới khi activity được khởi động lại từ màn hình khóa
        if (intent != null) {
            handleIntent()
        }
        
        Log.d(TAG, "onNewIntent called - isInitialIntent set to false, relying on LiveData for UI updates")
    }
    
    override fun onResume() {
        super.onResume()
        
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
     * Khởi động CallBackgroundService để hiển thị thông báo cuộc gọi
     */
    private fun startCallBackgroundService() {
        Log.d(TAG, "Starting CallBackgroundService...")
        Log.d(TAG, "Caller name: $callerName")
        Log.d(TAG, "Caller number: $callerNumber")
        
        // Kiểm tra quyền notification
        if (!checkNotificationPermission()) {
            Log.w(TAG, "Notification permission not granted")
        }
        
        val serviceIntent = Intent(this, CallBackgroundService::class.java).apply {
            putExtra(CallBackgroundService.EXTRA_CALLER_NAME, callerName)
            putExtra(CallBackgroundService.EXTRA_CALLER_NUMBER, callerNumber)
            putExtra(CallBackgroundService.EXTRA_CALL_STATE, Call.STATE_ACTIVE)
            putExtra(CallBackgroundService.EXTRA_CALL_TYPE, "outgoing")
        }
        
        try {
            val result = startService(serviceIntent)
            Log.d(TAG, "CallBackgroundService start result: $result")
            Log.d(TAG, "CallBackgroundService started for call notification")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start CallBackgroundService", e)
        }
    }
    
    /**
     * Kiểm tra quyền hiển thị notification
     */
    private fun checkNotificationPermission(): Boolean {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val enabled = notificationManager.areNotificationsEnabled()
            Log.d(TAG, "Notification permission enabled: $enabled")
            enabled
        } else {
            Log.d(TAG, "Android version < N, assuming notifications enabled")
            true
        }
    }
    
    /**
     * Kiểm tra xem CallBackgroundService có đang chạy không
     */
    private fun isCallBackgroundServiceRunning(): Boolean {
        val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        val runningServices = activityManager.getRunningServices(Integer.MAX_VALUE)
        
        for (serviceInfo in runningServices) {
            if (CallBackgroundService::class.java.name == serviceInfo.service.className) {
                Log.d(TAG, "CallBackgroundService is already running")
                return true
            }
        }
        
        Log.d(TAG, "CallBackgroundService is not running")
        return false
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
            // Real call - tìm kiếm contact từ SIM và hệ thống
            contactLookupHelper.findContactInfo(callerNumber)
        }
        
        // Hiển thị tên contact nếu tìm thấy
        if (contactInfo.name != null) {
            contactNameCaller.text = contactInfo.name
            contactNameCaller.visibility = android.view.View.VISIBLE
            phoneNumberCaller.text = callerNumber ?: "Unknown number"
            phoneNumberCaller.textSize = 16f // Giảm kích thước chữ cho số điện thoại
        } else if (!callerName.isNullOrEmpty() && callerName != callerNumber) {
            // Sử dụng tên từ intent nếu có
            contactNameCaller.text = callerName
            contactNameCaller.visibility = android.view.View.VISIBLE
            phoneNumberCaller.text = callerNumber ?: "Unknown number"
            phoneNumberCaller.textSize = 16f
        } else {
            // Chỉ hiển thị số điện thoại nếu không tìm thấy contact
            contactNameCaller.visibility = android.view.View.GONE
            phoneNumberCaller.text = callerNumber ?: "Unknown number"
            phoneNumberCaller.textSize = 20f // Kích thước chữ lớn cho số điện thoại
        }
        
        // Cập nhật callerName để sử dụng cho avatar
        if (contactInfo.name != null) {
            callerName = contactInfo.name
        }
        
        // Cập nhật avatar với thông tin contact từ SIM/hệ thống hoặc fake contact
        setupAvatarWithContactInfo(contactInfo)
        
        Log.d(TAG, "✅ CONTACT NAME: ${contactInfo.name}")
        Log.d(TAG, "✅ PHONE NUMBER: $callerNumber")
        Log.d(TAG, "✅ CONTACT FOUND: ${contactInfo.name != null}")
        Log.d(TAG, "✅ PHOTO URI: ${contactInfo.photoUri}")
    }
    
    
    /**
     * Tạo avatar với chữ cái đầu từ tên
     */
    private fun createInitialAvatar(name: String): Bitmap {
        val size = 200 // Kích thước avatar
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        
        // Màu nền ngẫu nhiên dựa trên tên
        val colors = arrayOf(
            Color.parseColor("#FF6B6B"), // Đỏ
            Color.parseColor("#4ECDC4"), // Xanh lá
            Color.parseColor("#45B7D1"), // Xanh dương
            Color.parseColor("#96CEB4"), // Xanh nhạt
            Color.parseColor("#FFEAA7"), // Vàng
            Color.parseColor("#DDA0DD"), // Tím
            Color.parseColor("#98D8C8"), // Xanh mint
            Color.parseColor("#F7DC6F")  // Vàng nhạt
        )
        val colorIndex = name.hashCode() % colors.size
        val backgroundColor = if (colorIndex < 0) colors[-colorIndex] else colors[colorIndex]
        
        // Vẽ nền tròn
        val paint = Paint().apply {
            isAntiAlias = true
            color = backgroundColor
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
        
        // Vẽ chữ cái đầu
        val textPaint = Paint().apply {
            isAntiAlias = true
            color = Color.WHITE
            textSize = size * 0.4f
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        
        val initial = name.take(1).uppercase()
        val textBounds = Rect()
        textPaint.getTextBounds(initial, 0, initial.length, textBounds)
        val textY = size / 2f + textBounds.height() / 2f
        
        canvas.drawText(initial, size / 2f, textY, textPaint)
        
        return bitmap
    }
    
    /**
     * Thiết lập avatar với thông tin contact
     */
    private fun setupAvatarWithContactInfo(contactInfo: ContactInfo) {
        avatarHelper.setupAvatar(imageAvatar, contactInfo.name, contactInfo.photoUri)
    }
    
    /**
     * Thiết lập avatar cho cuộc gọi (deprecated - sử dụng setupAvatarWithContactInfo)
     */
    private fun setupAvatar() {
        // Nếu có tên liên hệ, hiển thị avatar với chữ cái đầu
        if (!callerName.isNullOrEmpty()) {
            // TODO: Implement avatar với chữ cái đầu hoặc ảnh từ contact
            imageAvatar.setImageResource(R.drawable.ic_person)
        } else {
            // Hiển thị avatar mặc định cho số lạ
            imageAvatar.setImageResource(R.drawable.ic_person)
        }
    }
    
    /**
     * Bắt đầu đếm thời gian cuộc gọi
     */
    private fun startCallTimer() {
        callStartTime = System.currentTimeMillis()
        callTimer = object : android.os.CountDownTimer(Long.MAX_VALUE, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val elapsedTime = System.currentTimeMillis() - callStartTime
                val seconds = (elapsedTime / 1000).toInt()
                val minutes = seconds / 60
                val remainingSeconds = seconds % 60
                
                val timeString = String.format("%02d:%02d", minutes, remainingSeconds)
                textCallStatus.text = timeString
            }
            
            override fun onFinish() {
                // Timer sẽ không bao giờ kết thúc vì sử dụng Long.MAX_VALUE
            }
        }
        callTimer?.start()
    }
    
    /**
     * Dừng đếm thời gian cuộc gọi
     */
    private fun stopCallTimer() {
        callTimer?.cancel()
        callTimer = null
        callStartTime = 0 // Reset start time để có thể khởi tạo lại nếu cần
    }
    
    
    /**
     * Load wallpaper background từ URL đã lưu
     */
    private fun loadWallpaperBackground() {
        // Check if this is a fake call with custom background
        if (isFakeCall) {
            val backgroundType = intent.getStringExtra("background_type")
            val isPreviewMode = intent.getBooleanExtra("is_preview_mode", false)
            val previewIsDark = intent.getBooleanExtra("preview_is_dark", true)
            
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
                            
                            // Áp dụng theme cho preview
                            if (isPreviewMode) {
                                applyTextColorTheme(previewIsDark)
                            }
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
                            
                            // Áp dụng theme cho preview
                            if (isPreviewMode) {
                                applyTextColorTheme(previewIsDark)
                            }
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
            
            // Áp dụng theme mặc định (light theme cho bg_call)
            applyTextColorTheme(false)
        }
    }
    
    /**
     * Áp dụng theme cho cả text và nền activity
     * @param isDark true = nền sáng (sử dụng màu cho nền sáng), false = nền tối (sử dụng màu cho nền tối)
     */
    private fun applyTextColorTheme(isDark: Boolean) {
        val primaryTextColor = if (isDark) {
            ContextCompat.getColor(this, R.color.text_light_theme_primary)  // Màu cho nền sáng
        } else {
            ContextCompat.getColor(this, R.color.text_dark_theme_primary)  // Màu cho nền tối
        }
        
        val secondaryTextColor = if (isDark) {
            ContextCompat.getColor(this, R.color.text_light_theme_secondary)  // Màu phụ cho nền sáng
        } else {
            ContextCompat.getColor(this, R.color.text_dark_theme_secondary)  // Màu phụ cho nền tối
        }
        
        // Áp dụng màu cho các TextView
        contactNameCaller.setTextColor(primaryTextColor)
        phoneNumberCaller.setTextColor(primaryTextColor)
        textCallStatus.setTextColor(secondaryTextColor)
        
        // Áp dụng màu cho tất cả TextView trong layout_call_controls_container
        val controlsContainer = findViewById<LinearLayout>(R.id.layout_call_controls_container)
        applyTextColorToAllTextViews(controlsContainer, primaryTextColor)
        
        // Áp dụng theme cho button và icon
        applyButtonTheme(isDark)
        
        // Thay đổi nền của activity dựa trên theme
        val rootLayout = findViewById<androidx.constraintlayout.widget.ConstraintLayout>(R.id.root_layout)
        val overlayColor = if (isDark) {
            ContextCompat.getColor(this, R.color.background_light_theme_overlay)  // Overlay sáng cho nền sáng
        } else {
            ContextCompat.getColor(this, R.color.background_dark_theme_overlay)  // Overlay tối cho nền tối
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
     * Áp dụng theme cho button và icon
     * @param isDark true = nền sáng, false = nền tối
     */
    private fun applyButtonTheme(isDark: Boolean) {
        if (isDark) {
            // Nền sáng - sử dụng button và icon mặc định
            buttonMute.setImageResource(R.drawable.ic_mic)
            buttonSpeaker.setImageResource(R.drawable.ic_speaker)
            buttonHold.setImageResource(R.drawable.ic_pause)
            buttonAdd.setImageResource(R.drawable.ic_add_contact)
            buttonEndCall.setImageResource(R.drawable.ic_call_outgoing)
            buttonKeypad.setImageResource(R.drawable.ic_keypad)
            
            // Sử dụng background mặc định
            buttonMute.setBackgroundResource(R.drawable.button_selector)
            buttonSpeaker.setBackgroundResource(R.drawable.button_selector)
            buttonHold.setBackgroundResource(R.drawable.button_selector)
            buttonAdd.setBackgroundResource(R.drawable.button_selector)
            buttonKeypad.setBackgroundResource(R.drawable.button_selector)
            buttonEndCall.setBackgroundResource(R.drawable.bg_decline_button)
            
        } else {
            // Nền tối - sử dụng button và icon màu đen
            buttonMute.setImageResource(R.drawable.ic_mic_black)
            buttonSpeaker.setImageResource(R.drawable.ic_speaker_black)
            buttonHold.setImageResource(R.drawable.ic_pause_black)
            buttonAdd.setImageResource(R.drawable.ic_add_contact_black)
            buttonEndCall.setImageResource(R.drawable.ic_call_outgoing_black)
            buttonKeypad.setImageResource(R.drawable.ic_keypad_black)
            
            // Sử dụng background màu xám trắng
            buttonMute.setBackgroundResource(R.drawable.button_selector_light)
            buttonSpeaker.setBackgroundResource(R.drawable.button_selector_light)
            buttonHold.setBackgroundResource(R.drawable.button_selector_light)
            buttonAdd.setBackgroundResource(R.drawable.button_selector_light)
            buttonKeypad.setBackgroundResource(R.drawable.button_selector_light)
            buttonEndCall.setBackgroundResource(R.drawable.bg_decline_button_light)
        }
        
        Log.d(TAG, "Button theme applied: ${if (isDark) "Light Background" else "Dark Background"}")
    }
    
    companion object {
        const val EXTRA_CALL_STATE = "call_state"
        const val EXTRA_CALL_HANDLE = "call_handle"
        const val EXTRA_CALL_DISPLAY_NAME = "call_display_name"
        
        private const val TAG = "CallActivity"
    }
}
