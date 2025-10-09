package com.example.mycall.fake

import android.content.Context
import android.content.Intent
import android.os.CountDownTimer
import android.util.Log
import com.example.mycall.data.contact.Contact
import com.example.mycall.ui.call.CallActivity
import com.example.mycall.ui.call.IncomingCallActivity

/**
 * FakeCallManager - Quản lý logic cuộc gọi giả định
 */
class FakeCallManager(private val context: Context) {
    
    private var countDownTimer: CountDownTimer? = null
    private var isFakeCallActive = false
    private var selectedContact: Contact? = null
    private var countdownSeconds = 0
    
    companion object {
        private const val TAG = "FakeCallManager"
        const val EXTRA_FAKE_CALL = "fake_call"
        const val EXTRA_FAKE_CALL_TYPE = "fake_call_type"
        const val EXTRA_FAKE_CALL_CONTACT = "fake_call_contact"
    }
    
    /**
     * Bắt đầu cuộc gọi giả định với countdown timer
     */
    fun startFakeCall(contact: Contact, countdownSeconds: Int, callType: FakeCallType) {
        if (isFakeCallActive) {
            Log.w(TAG, "Fake call is already active")
            return
        }
        
        this.selectedContact = contact
        this.countdownSeconds = countdownSeconds
        isFakeCallActive = true
        
        Log.d(TAG, "Starting fake call for ${contact.displayName} in $countdownSeconds seconds")
        
        // Bắt đầu countdown timer
        startCountdownTimer(contact, countdownSeconds, callType)
    }
    
    /**
     * Bắt đầu countdown timer
     */
    private fun startCountdownTimer(contact: Contact, seconds: Int, callType: FakeCallType) {
        countDownTimer = object : CountDownTimer((seconds * 1000).toLong(), 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val remainingSeconds = (millisUntilFinished / 1000).toInt()
                Log.d(TAG, "Fake call countdown: $remainingSeconds seconds remaining")
                
                // Có thể gửi broadcast để cập nhật UI countdown nếu cần
                // sendCountdownUpdate(remainingSeconds)
            }
            
            override fun onFinish() {
                Log.d(TAG, "Countdown finished, starting fake call")
                startFakeCallActivity(contact, callType)
            }
        }
        countDownTimer?.start()
    }
    
    /**
     * Khởi động activity cuộc gọi giả định
     */
    private fun startFakeCallActivity(contact: Contact, callType: FakeCallType) {
        val activityClass = when (callType) {
            FakeCallType.INCOMING -> IncomingCallActivity::class.java
            FakeCallType.OUTGOING -> CallActivity::class.java
        }
        
        val intent = Intent(context, activityClass).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or 
                   Intent.FLAG_ACTIVITY_CLEAR_TOP or
                   Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_FAKE_CALL, true)
            putExtra(EXTRA_FAKE_CALL_TYPE, callType.name)
            putExtra(EXTRA_FAKE_CALL_CONTACT, contact)
            putExtra(CallActivity.EXTRA_CALL_DISPLAY_NAME, contact.displayName)
            putExtra(CallActivity.EXTRA_CALL_HANDLE, contact.phoneNumber)
            putExtra(CallActivity.EXTRA_CALL_STATE, 
                if (callType == FakeCallType.INCOMING) 2 else 1) // RINGING for incoming, CONNECTING for outgoing
            putExtra("call_type", if (callType == FakeCallType.INCOMING) "incoming" else "outgoing")
        }
        
        try {
            context.startActivity(intent)
            Log.d(TAG, "Fake call activity started: ${activityClass.simpleName}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start fake call activity", e)
            isFakeCallActive = false
        }
    }
    
    /**
     * Hủy cuộc gọi giả định
     */
    fun cancelFakeCall() {
        if (countDownTimer != null) {
            countDownTimer?.cancel()
            countDownTimer = null
        }
        isFakeCallActive = false
        selectedContact = null
        countdownSeconds = 0
        Log.d(TAG, "Fake call cancelled")
    }
    
    /**
     * Kết thúc cuộc gọi giả định
     */
    fun endFakeCall() {
        isFakeCallActive = false
        selectedContact = null
        countdownSeconds = 0
        Log.d(TAG, "Fake call ended")
    }
    
    /**
     * Kiểm tra xem có cuộc gọi giả định đang hoạt động không
     */
    fun isFakeCallActive(): Boolean = isFakeCallActive
    
    /**
     * Lấy thông tin cuộc gọi giả định hiện tại
     */
    fun getCurrentFakeCallInfo(): FakeCallInfo? {
        return if (isFakeCallActive && selectedContact != null) {
            FakeCallInfo(selectedContact!!, countdownSeconds)
        } else null
    }
    
    /**
     * Cleanup khi destroy
     */
    fun cleanup() {
        cancelFakeCall()
    }
}

/**
 * Enum định nghĩa loại cuộc gọi giả định
 */
enum class FakeCallType {
    INCOMING,  // Cuộc gọi đến
    OUTGOING   // Cuộc gọi đi
}

/**
 * Data class chứa thông tin cuộc gọi giả định
 */
data class FakeCallInfo(
    val contact: Contact,
    val countdownSeconds: Int
)
