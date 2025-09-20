package com.example.mycall.ui.call

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.telecom.Call
import android.telecom.TelecomManager
import android.util.Log
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Observer
import com.example.mycall.R
import com.example.mycall.call.CallManager
import com.example.mycall.call.CallState
import com.example.mycall.call.AudioRouteManager
import com.example.mycall.call.AudioRoute
import com.example.mycall.data.sim.SIMHelper

class CallActivity : AppCompatActivity() {
    
    private lateinit var callManager: CallManager
    private lateinit var simHelper: SIMHelper
    private lateinit var audioRouteManager: AudioRouteManager
    
    // UI Components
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
    
    private lateinit var layoutActionButtons: LinearLayout
    private lateinit var layoutCallControls: LinearLayout
    
    private var callerName: String? = null
    private var callerNumber: String? = null
    private var isIncomingCall: Boolean = false
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_call)
        
        initViews()
        initCallManager()
        handleIntent()
        setupClickListeners()
        observeCallState()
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
        
        layoutActionButtons = findViewById(R.id.layout_action_buttons)
        layoutCallControls = findViewById(R.id.layout_call_controls)
    }
    
    private fun initCallManager() {
        callManager = CallManager.getInstance()
        simHelper = SIMHelper(this)
        audioRouteManager = AudioRouteManager(this)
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
            finish()
        }
        
        buttonMute.setOnClickListener {
            callManager.toggleMute()
        }
        
        buttonSpeaker.setOnClickListener {
            audioRouteManager.toggleSpeaker()
        }
        
        buttonHold.setOnClickListener {
            if (callManager.isHold.value == true) {
                callManager.unholdCall()
            } else {
                callManager.holdCall()
            }
        }
    }
    
    private fun observeCallState() {
        callManager.callState.observe(this, Observer { state ->
            updateUIForCallState(state)
        })
        
        callManager.isMuted.observe(this, Observer { isMuted ->
            buttonMute.alpha = if (isMuted) 0.5f else 1.0f
        })
        
        audioRouteManager.currentAudioRoute.observe(this, Observer { audioRoute ->
            // Cập nhật UI dựa trên audio route hiện tại
            when (audioRoute) {
                AudioRoute.SPEAKER -> {
                    buttonSpeaker.alpha = 1.0f
                    buttonSpeaker.setImageResource(R.drawable.ic_speaker)
                }
                AudioRoute.BLUETOOTH -> {
                    buttonSpeaker.alpha = 1.0f
                    buttonSpeaker.setImageResource(R.drawable.ic_call) // TODO: Thêm icon Bluetooth
                }
                AudioRoute.WIRED_HEADSET -> {
                    buttonSpeaker.alpha = 1.0f
                    buttonSpeaker.setImageResource(R.drawable.ic_call) // TODO: Thêm icon headset
                }
                else -> {
                    buttonSpeaker.alpha = 0.6f
                    buttonSpeaker.setImageResource(R.drawable.ic_speaker)
                }
            }
        })
        
        callManager.isHold.observe(this, Observer { isHold ->
            buttonHold.alpha = if (isHold) 0.5f else 1.0f
        })
    }
    
    private fun updateUIForCallState(state: CallState) {
        when (state) {
            CallState.RINGING -> {
                textCallStatus.text = "Cuộc gọi đến"
                layoutActionButtons.visibility = android.view.View.VISIBLE
                layoutCallControls.visibility = android.view.View.GONE
            }
            CallState.CONNECTING -> {
                textCallStatus.text = "Đang kết nối..."
                layoutActionButtons.visibility = android.view.View.GONE
                layoutCallControls.visibility = android.view.View.VISIBLE
            }
            CallState.ACTIVE -> {
                textCallStatus.text = "Đang gọi"
                layoutActionButtons.visibility = android.view.View.GONE
                layoutCallControls.visibility = android.view.View.VISIBLE
            }
            CallState.HOLDING -> {
                textCallStatus.text = "Tạm dừng"
                layoutActionButtons.visibility = android.view.View.GONE
                layoutCallControls.visibility = android.view.View.VISIBLE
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
    
    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "CallActivity destroyed")
    }
    
    companion object {
        const val EXTRA_CALL_STATE = "call_state"
        const val EXTRA_CALL_HANDLE = "call_handle"
        const val EXTRA_CALL_DISPLAY_NAME = "call_display_name"
        
        private const val TAG = "CallActivity"
    }
}
