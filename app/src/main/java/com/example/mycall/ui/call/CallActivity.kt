package com.example.mycall.ui.call

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.telecom.Call
import android.util.Log
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Observer
import com.bumptech.glide.Glide
import com.bumptech.glide.request.RequestOptions
import com.example.mycall.R
import com.example.mycall.call.CallManager
import com.example.mycall.call.CallState
import com.example.mycall.call.AudioRouteManager
import com.example.mycall.call.AudioRoute
import com.example.mycall.data.sim.SIMHelper
import com.example.mycall.ui.wallpaper.WallpaperManager
import com.example.mycall.call.CallNotificationManager

class CallActivity : AppCompatActivity() {
    
    private lateinit var callManager: CallManager
    private lateinit var simHelper: SIMHelper
    private lateinit var audioRouteManager: AudioRouteManager
    private lateinit var notificationManager: CallNotificationManager
    
    // Các thành phần giao diện người dùng
    private lateinit var textCallerName: TextView
    private lateinit var textCallerNumber: TextView
    private lateinit var textCallStatus: TextView
    private lateinit var textSimName: TextView
    private lateinit var imageSimIcon: ImageButton
    
    private lateinit var buttonAnswer: ImageButton
    private lateinit var buttonDecline: ImageButton
    private lateinit var buttonMute: ImageButton
    private lateinit var buttonSpeaker: ImageButton
    private lateinit var buttonHold: ImageButton
    private lateinit var buttonAdd: ImageButton
    private lateinit var buttonEndCall: ImageButton
    private lateinit var buttonKeypad: ImageButton
    
    private lateinit var layoutActionButtons: LinearLayout
    private lateinit var layoutCallControlsContainer: LinearLayout
    private lateinit var layoutTopControls: LinearLayout
    private lateinit var layoutBottomControls: LinearLayout
    
    private var keypadDialog: AlertDialog? = null
    
    private var callerName: String? = null
    private var callerNumber: String? = null
    private var isIncomingCall: Boolean = false
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Bật hiển thị edge-to-edge
        WindowCompat.setDecorFitsSystemWindows(window, false)
        
        setContentView(R.layout.activity_call)
        
        // Thiết lập xử lý system window insets
        setupSystemWindowInsets()
        
        initViews()
        initCallManager()
        handleIntent()
        setupClickListeners()
        observeCallState()
        loadWallpaperBackground()
    }
    
    private fun initViews() {
        textCallerName = findViewById(R.id.text_caller_name)
        textCallerNumber = findViewById(R.id.text_caller_number)
        textCallStatus = findViewById(R.id.text_call_status)
        textSimName = findViewById(R.id.text_sim_name)
        imageSimIcon = findViewById(R.id.image_sim_icon)
        
        buttonAnswer = findViewById(R.id.button_answer)
        buttonDecline = findViewById(R.id.button_decline)
        buttonMute = findViewById(R.id.button_mute)
        buttonSpeaker = findViewById(R.id.button_speaker)
        buttonHold = findViewById(R.id.button_hold)
        buttonAdd = findViewById(R.id.button_add)
        buttonEndCall = findViewById(R.id.button_end_call)
        buttonKeypad = findViewById(R.id.button_keypad)
        
        layoutActionButtons = findViewById(R.id.layout_action_buttons)
        layoutCallControlsContainer = findViewById(R.id.layout_call_controls_container)
        layoutTopControls = findViewById(R.id.layout_top_controls)
        layoutBottomControls = findViewById(R.id.layout_bottom_controls)
    }
    
    private fun initCallManager() {
        callManager = CallManager.getInstance()
        simHelper = SIMHelper(this)
        notificationManager = CallNotificationManager(this)
        
        // Lấy AudioRouteManager từ CallManager (đã được tạo trong CallService)
        audioRouteManager = callManager.getAudioRouteManager() ?: AudioRouteManager(this)
    }
    
    private fun handleIntent() {
        val intent = intent
        
        // Lấy thông tin từ intent
        callerName = intent.getStringExtra(EXTRA_CALL_DISPLAY_NAME)
        callerNumber = intent.getStringExtra(EXTRA_CALL_HANDLE)
        val callState = intent.getIntExtra(EXTRA_CALL_STATE, Call.STATE_NEW)
        
        // Xác định loại cuộc gọi
        isIncomingCall = callState == Call.STATE_RINGING
        
        // Hiển thị thông tin
        textCallerName.text = callerName ?: "Số không xác định"
        textCallerNumber.text = callerNumber ?: ""
        
        // Hiển thị SIM đang sử dụng
        val currentSIM = simHelper.getDefaultSIMForCall()
        textSimName.text = currentSIM.displayName
        
        // Ẩn/hiện các nút phù hợp
        updateUIForCallState(callState)
    }
    
    private fun setupClickListeners() {
        buttonAnswer.setOnClickListener {
            callManager.answerCall()
        }
        
        buttonDecline.setOnClickListener {
            callManager.rejectCall()
            // Ẩn notification cuộc gọi đến ngay lập tức
            notificationManager.hideIncomingCallNotification()
            Log.d(TAG, "Decline button pressed - Incoming notification hidden")
            finish()
        }
        
        // 1. button_mute: Bật/tắt microphone
        buttonMute.setOnClickListener {
            val success = audioRouteManager.toggleMute()
            if (success) {
                val isMuted = audioRouteManager.isMuted.value ?: false
                val message = if (isMuted) "Micro đã tắt" else "Micro đã bật"
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                
                // Cập nhật trạng thái chọn nút - màu nền sẽ thay đổi từ #5F6062 sang #EBEDF0
                buttonMute.isSelected = isMuted
                updateButtonTint(buttonMute, isMuted)
            }
        }
        
        // 2. button_speaker: Chuyển đổi giữa tai nghe và loa ngoài
        buttonSpeaker.setOnClickListener {
            Log.d(TAG, "Speaker button clicked")
            val success = audioRouteManager.toggleSpeaker()
            Log.d(TAG, "Toggle speaker result: $success")
            
            if (success) {
                val currentRoute = audioRouteManager.currentAudioRoute.value
                val isSpeakerOn = currentRoute == AudioRoute.SPEAKER
                val message = when (currentRoute) {
                    AudioRoute.SPEAKER -> "Đã chuyển sang loa ngoài"
                    AudioRoute.EARPIECE -> "Đã chuyển sang loa thoại"
                    else -> "Đã chuyển audio route"
                }
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                
                // Cập nhật trạng thái chọn nút
                buttonSpeaker.isSelected = isSpeakerOn
                updateButtonTint(buttonSpeaker, isSpeakerOn)
            } else {
                Toast.makeText(this, "Không thể thay đổi audio route", Toast.LENGTH_SHORT).show()
            }
        }
        
        // 3. button_hold: Pause/resume call for the other party
        buttonHold.setOnClickListener {
            val isCurrentlyHold = callManager.isHold.value ?: false
            if (isCurrentlyHold) {
                callManager.unholdCall()
                Toast.makeText(this, "Đã tiếp tục cuộc gọi", Toast.LENGTH_SHORT).show()
                // Màu nền sẽ thay đổi từ #EBEDF0 sang #5F6062 (unselected)
                buttonHold.isSelected = false
                updateButtonTint(buttonHold, false)
            } else {
                callManager.holdCall()
                Toast.makeText(this, "Đã tạm dừng cuộc gọi", Toast.LENGTH_SHORT).show()
                // Màu nền sẽ thay đổi từ #5F6062 sang #EBEDF0 (selected)
                buttonHold.isSelected = true
                updateButtonTint(buttonHold, true)
            }
        }
        
        // 4. button_add: Add new call while current call is active
        buttonAdd.setOnClickListener {
            showAddCallDialog()
        }
        
        buttonEndCall.setOnClickListener {
            callManager.endCall()
            // Ẩn notification cuộc gọi đi ngay lập tức
            notificationManager.hideOutgoingCallNotification()
            Log.d(TAG, "End call button pressed - Outgoing notification hidden")
            finish()
        }
        
        // 5. button_keypad: Show DTMF keypad for tone input
        buttonKeypad.setOnClickListener {
            showKeypadDialog()
        }
    }
    
    private fun observeCallState() {
        callManager.callState.observe(this, Observer { state ->
            updateUIForCallState(state)
        })
        
        callManager.isMuted.observe(this, Observer { isMuted ->
            buttonMute.alpha = if (isMuted) 0.5f else 1.0f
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
            buttonMute.alpha = if (isMuted) 0.5f else 1.0f
        })
        
        callManager.isHold.observe(this, Observer { isHold ->
            buttonHold.alpha = if (isHold) 0.5f else 1.0f
            buttonHold.isSelected = isHold
            updateButtonTint(buttonHold, isHold)
        })
        
        // Ẩn notification khi cuộc gọi kết thúc
        callManager.callState.observe(this, Observer { state ->
            if (state == CallState.DISCONNECTED) {
                // Ẩn tất cả notification cuộc gọi
                notificationManager.hideAllCallNotifications()
                Log.d(TAG, "Call ended - All notifications hidden")
            }
        })
    }
    
    private fun updateUIForCallState(state: CallState) {
        when (state) {
            CallState.RINGING -> {
                textCallStatus.text = "Cuộc gọi đến"
                layoutActionButtons.visibility = android.view.View.VISIBLE
                layoutCallControlsContainer.visibility = android.view.View.GONE
            }
            CallState.CONNECTING -> {
                textCallStatus.text = "Đang kết nối..."
                layoutActionButtons.visibility = android.view.View.GONE
                layoutCallControlsContainer.visibility = android.view.View.VISIBLE
            }
            CallState.ACTIVE -> {
                textCallStatus.text = "Đang gọi"
                layoutActionButtons.visibility = android.view.View.GONE
                layoutCallControlsContainer.visibility = android.view.View.VISIBLE
            }
            CallState.HOLDING -> {
                textCallStatus.text = "Tạm dừng"
                layoutActionButtons.visibility = android.view.View.GONE
                layoutCallControlsContainer.visibility = android.view.View.VISIBLE
            }
            CallState.DISCONNECTED -> {
                textCallStatus.text = "Cuộc gọi kết thúc"
                finish()
            }
            else -> {
                textCallStatus.text = "Trạng thái không xác định"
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
            else -> CallState.UNKNOWN
        }
        updateUIForCallState(callState)
    }
    
    /**
     * Hiển thị dialog để thêm cuộc gọi mới
     */
    private fun showAddCallDialog() {
        val input = android.widget.EditText(this).apply {
            hint = "Nhập số điện thoại"
            inputType = android.text.InputType.TYPE_CLASS_PHONE
        }
        
        AlertDialog.Builder(this)
            .setTitle("Thêm cuộc gọi mới")
            .setMessage("Nhập số điện thoại để gọi thêm:")
            .setView(input)
            .setPositiveButton("Gọi") { _, _ ->
                val phoneNumber = input.text.toString().trim()
                if (phoneNumber.isNotEmpty()) {
                    makeAdditionalCall(phoneNumber)
                } else {
                    Toast.makeText(this, "Vui lòng nhập số điện thoại", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Hủy", null)
            .show()
    }
    
    /**
     * Thực hiện cuộc gọi thêm
     */
    private fun makeAdditionalCall(phoneNumber: String) {
        try {
            // Hold current call first
            if (callManager.isHold.value != true) {
                callManager.holdCall()
                Toast.makeText(this, "Đã tạm dừng cuộc gọi hiện tại", Toast.LENGTH_SHORT).show()
            }
            
            // Start new call using Intent
            val intent = Intent(Intent.ACTION_CALL).apply {
                data = Uri.parse("tel:$phoneNumber")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            
            if (intent.resolveActivity(packageManager) != null) {
                startActivity(intent)
                Toast.makeText(this, "Đang gọi $phoneNumber", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Không thể thực hiện cuộc gọi", Toast.LENGTH_SHORT).show()
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error making additional call", e)
            Toast.makeText(this, "Lỗi khi thực hiện cuộc gọi: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    /**
     * Hiển thị bàn phím DTMF
     */
    private fun showKeypadDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_keypad, null)
        val displayText = dialogView.findViewById<TextView>(R.id.text_keypad_display)
        val clearButton = dialogView.findViewById<Button>(R.id.btn_keypad_clear)
        val closeButton = dialogView.findViewById<Button>(R.id.btn_keypad_close)
        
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
                displayText.text = currentInput
                
                // Send DTMF tone to the other party
                val success = callManager.sendDtmf(digit)
                if (success) {
                    Log.d(TAG, "DTMF tone sent: $digit")
                } else {
                    Log.w(TAG, "Failed to send DTMF tone: $digit")
                }
            }
        }
        
        clearButton.setOnClickListener {
            currentInput = ""
            displayText.text = ""
        }
        
        closeButton.setOnClickListener {
            keypadDialog?.dismiss()
        }
        
        keypadDialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setTitle("Bàn phím")
            .setCancelable(true)
            .create()
        
        keypadDialog?.show()
    }
    
    override fun onDestroy() {
        keypadDialog?.dismiss()
        // Ẩn tất cả notification khi activity bị destroy
        notificationManager.hideAllCallNotifications()
        Log.d(TAG, "CallActivity destroyed - All notifications hidden")
        super.onDestroy()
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
                    button.setImageResource(R.drawable.ic_mute)
                    button.setColorFilter(android.graphics.Color.BLACK)
                } else {
                    button.setImageResource(R.drawable.ic_mute)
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
    
    private fun setupSystemWindowInsets() {
        val rootView = findViewById<android.view.ViewGroup>(android.R.id.content)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { view, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(insets.left, insets.top, insets.right, insets.bottom)
            windowInsets
        }
    }
    
    /**
     * Load wallpaper background từ URL đã lưu
     */
    private fun loadWallpaperBackground() {
        val selectedWallpaper = WallpaperManager.getSelectedWallpaper(this)
        val rootView = findViewById<androidx.constraintlayout.widget.ConstraintLayout>(R.id.root_layout)
        
        if (selectedWallpaper != null) {
            // Sử dụng Glide để load ảnh từ URL và set làm background
            Glide.with(this)
                .load(selectedWallpaper.imageUrl)
                .apply(
                    RequestOptions()
                        .centerCrop()
                        .placeholder(R.drawable.bg_call) // Fallback background
                        .error(R.drawable.bg_call) // Error background
                )
                .into(object : com.bumptech.glide.request.target.CustomTarget<android.graphics.drawable.Drawable>() {
                    override fun onResourceReady(
                        resource: android.graphics.drawable.Drawable,
                        transition: com.bumptech.glide.request.transition.Transition<in android.graphics.drawable.Drawable>?
                    ) {
                        rootView.background = resource
                        Log.d(TAG, "Wallpaper loaded: ${selectedWallpaper.name}")
                    }
                    
                    override fun onLoadCleared(placeholder: android.graphics.drawable.Drawable?) {
                        // Không cần xử lý gì khi clear
                    }
                })
        } else {
            // Sử dụng background mặc định nếu không có wallpaper
            rootView.setBackgroundResource(R.drawable.bg_call)
            Log.d(TAG, "No wallpaper selected, using default background")
        }
    }
    
    companion object {
        const val EXTRA_CALL_STATE = "call_state"
        const val EXTRA_CALL_HANDLE = "call_handle"
        const val EXTRA_CALL_DISPLAY_NAME = "call_display_name"
        
        private const val TAG = "CallActivity"
    }
}
