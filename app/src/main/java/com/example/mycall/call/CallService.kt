package com.example.mycall.call

import android.content.Intent
import android.os.Bundle
import android.telecom.Call
import android.telecom.InCallService
import android.util.Log
import com.example.mycall.ui.call.CallActivity

/**
 * CallService - InCallService để xử lý cuộc gọi đang diễn ra
 */
class CallService : InCallService() {
    
    private var currentCall: Call? = null
    
    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        currentCall = call
        Log.d(TAG, "Call added: ${call.details.handle}")
        
        // Đăng ký callback cho cuộc gọi
        call.registerCallback(callCallback)
        
        // Mở CallActivity để hiển thị giao diện cuộc gọi
        openCallActivity(call)
    }
    
    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        Log.d(TAG, "Call removed: ${call.details.handle}")
        
        // Hủy đăng ký callback
        call.unregisterCallback(callCallback)
        
        if (currentCall == call) {
            currentCall = null
        }
    }
    
    private fun openCallActivity(call: Call) {
        val intent = Intent(this, CallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("call_id", call.details.handle?.toString())
            putExtra("call_state", call.state)
            putExtra("caller_display_name", call.details.callerDisplayName)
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