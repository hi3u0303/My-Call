package com.example.mycall.call

import android.content.Intent
import android.os.Bundle
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.util.Log
import com.example.mycall.ui.call.CallActivity

/**
 * CallService - InCallService để xử lý cuộc gọi đang diễn ra
 */
class CallService : InCallService() {
    
    private var currentCall: Call? = null
    private lateinit var callManager: CallManager
    private lateinit var audioRouteManager: AudioRouteManager
    
    override fun onCreate() {
        super.onCreate()
        callManager = CallManager.getInstance()
        callManager.setInCallService(this)
        
        // Tạo AudioRouteManager và đăng ký với CallManager
        audioRouteManager = AudioRouteManager(this)
        callManager.setAudioRouteManager(audioRouteManager)
        
        Log.d(TAG, "CallService created")
    }
    
    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        currentCall = call
        Log.d(TAG, "Call added: ${call.details.handle}")
        
        // Đăng ký callback cho cuộc gọi
        call.registerCallback(callCallback)
        
        // Thông báo cho CallManager
        callManager.onCallAdded(call)
        
        // Cập nhật AudioRouteManager với InCallService
        audioRouteManager.setInCallService(this)
        
        // Khởi tạo audio state từ cuộc gọi hiện tại
        val currentAudioState = callAudioState
        audioRouteManager.updateAudioState(currentAudioState)
        
        // Mở CallActivity để hiển thị giao diện cuộc gọi
        openCallActivity(call)
    }
    
    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        Log.d(TAG, "Call removed: ${call.details.handle}")
        
        // Hủy đăng ký callback
        call.unregisterCallback(callCallback)
        
        // Thông báo cho CallManager
        callManager.onCallRemoved(call)
        
        if (currentCall == call) {
            currentCall = null
        }
    }
    
    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        super.onCallAudioStateChanged(audioState)
        Log.d(TAG, "Call audio state changed: ${audioState?.route}")
        
        // Cập nhật AudioRouteManager với audio state mới
        audioRouteManager.updateAudioState(audioState)
    }
    
    private fun openCallActivity(call: Call) {
        val intent = Intent(this, CallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(CallActivity.EXTRA_CALL_HANDLE, call.details.handle?.toString())
            putExtra(CallActivity.EXTRA_CALL_STATE, call.details.state)
            putExtra(CallActivity.EXTRA_CALL_DISPLAY_NAME, call.details.callerDisplayName)
        }
        startActivity(intent)
    }
    
    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            super.onStateChanged(call, state)
            Log.d(TAG, "Call state changed: $state")
            
            when (state) {
                Call.STATE_CONNECTING -> {
                    Log.d(TAG, "Call connecting...")
                }
                Call.STATE_RINGING -> {
                    Log.d(TAG, "Call ringing...")
                }
                Call.STATE_ACTIVE -> {
                    Log.d(TAG, "Call active")
                }
                Call.STATE_DISCONNECTED -> {
                    Log.d(TAG, "Call disconnected")
                }
            }
        }
        
        override fun onDetailsChanged(call: Call, details: Call.Details) {
            super.onDetailsChanged(call, details)
            Log.d(TAG, "Call details changed")
        }
    }
    
    companion object {
        private const val TAG = "CallService"
    }
}