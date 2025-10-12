package com.example.mycall.fake

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.CountDownTimer
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.example.mycall.R
import com.example.mycall.data.contact.Contact
import com.example.mycall.ui.call.CallActivity
import com.example.mycall.ui.call.IncomingCallActivity
import com.example.mycall.utils.AnalyticsHelper

/**
 * FakeCallManager - Quản lý logic cuộc gọi giả định
 */
class FakeCallManager(context: Context) {
    
    private val appContext: Context = context.applicationContext
    private val notificationManager: NotificationManager = 
        appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    
    private var countDownTimer: CountDownTimer? = null
    private var isFakeCallActive = false
    private var selectedContact: Contact? = null
    private var countdownSeconds = 0
    
    companion object {
        private const val TAG = "FakeCallManager"
        const val EXTRA_FAKE_CALL = "fake_call"
        const val EXTRA_FAKE_CALL_TYPE = "fake_call_type"
        const val EXTRA_FAKE_CALL_CONTACT = "fake_call_contact"
        
        private const val NOTIFICATION_CHANNEL_ID = "fake_call_countdown_channel"
        private const val NOTIFICATION_CHANNEL_NAME = "Fake Call Countdown"
        private const val NOTIFICATION_ID = 9999
    }
    
    init {
        createNotificationChannel()
    }
    
    /**
     * Tạo notification channel cho countdown
     */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                NOTIFICATION_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Shows countdown for fake call"
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    /**
     * Validate phone number
     */
    private fun isValidPhoneNumber(phoneNumber: String): Boolean {
        if (phoneNumber.isBlank()) return false
        
        // Remove all spaces and dashes
        val cleanNumber = phoneNumber.replace(Regex("[\\s-]"), "")
        
        // Phone number must:
        // - Contain at least 3 digits
        // - Only contain digits, +, (, ), spaces, and dashes
        // - Start with + or digit
        val phoneRegex = Regex("^\\+?[0-9()\\s-]{3,}$")
        if (!phoneRegex.matches(phoneNumber)) return false
        
        // Count digits (must have at least 3 digits)
        val digitCount = cleanNumber.count { it.isDigit() }
        return digitCount >= 3
    }
    
    /**
     * Bắt đầu cuộc gọi giả định với countdown timer
     */
    fun startFakeCall(contact: Contact, countdownSeconds: Int, callType: FakeCallType) {
        if (isFakeCallActive) {
            Log.w(TAG, "Fake call is already active")
            showToast("Fake call is already active")
            return
        }
        
        // Validate phone number
        if (!isValidPhoneNumber(contact.phoneNumber)) {
            Log.e(TAG, "Invalid phone number: ${contact.phoneNumber}")
            showToast("Invalid phone number: ${contact.phoneNumber}")
            return
        }
        
        this.selectedContact = contact
        this.countdownSeconds = countdownSeconds
        isFakeCallActive = true
        
        Log.d(TAG, "Starting fake call for ${contact.displayName} in $countdownSeconds seconds")
        
        // Log analytics event
        AnalyticsHelper.logFakeCallStarted(callType.name.lowercase(), countdownSeconds)
        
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
                
                // Cập nhật notification với countdown
                updateCountdownNotification(contact, remainingSeconds, callType)
            }
            
            override fun onFinish() {
                Log.d(TAG, "Countdown finished, starting fake call")
                
                // Xóa notification countdown
                cancelNotification()
                
                // Bắt đầu fake call activity
                startFakeCallActivity(contact, callType)
            }
        }
        
        // Hiển thị notification ban đầu
        updateCountdownNotification(contact, seconds, callType)
        
        countDownTimer?.start()
    }
    
    /**
     * Cập nhật notification countdown
     */
    private fun updateCountdownNotification(contact: Contact, remainingSeconds: Int, callType: FakeCallType) {
        val callTypeText = if (callType == FakeCallType.INCOMING) "incoming" else "outgoing"
        
        val notification = NotificationCompat.Builder(appContext, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_phone)
            .setContentTitle("Fake Call Starting Soon")
            .setContentText("$callTypeText call from ${contact.displayName} in $remainingSeconds seconds")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setOngoing(true)
            .setAutoCancel(false)
            .setProgress(countdownSeconds, countdownSeconds - remainingSeconds, false)
            .build()
        
        notificationManager.notify(NOTIFICATION_ID, notification)
    }
    
    /**
     * Hủy notification
     */
    private fun cancelNotification() {
        notificationManager.cancel(NOTIFICATION_ID)
    }
    
    /**
     * Hiển thị Toast message
     */
    private fun showToast(message: String) {
        // Post to main thread to show toast
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            Toast.makeText(appContext, message, Toast.LENGTH_SHORT).show()
        }
    }
    
    /**
     * Khởi động activity cuộc gọi giả định
     */
    private fun startFakeCallActivity(contact: Contact, callType: FakeCallType) {
        val activityClass = when (callType) {
            FakeCallType.INCOMING -> IncomingCallActivity::class.java
            FakeCallType.OUTGOING -> CallActivity::class.java
        }
        
        val intent = Intent(appContext, activityClass).apply {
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
            appContext.startActivity(intent)
            Log.d(TAG, "Fake call activity started: ${activityClass.simpleName}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start fake call activity", e)
            
            // Log exception to Crashlytics
            AnalyticsHelper.logException(e)
            AnalyticsHelper.logCrashMessage("Failed to start fake call activity")
            AnalyticsHelper.setCustomKey("fake_call_type", callType.name)
            
            isFakeCallActive = false
            
            // Thông báo cho user khi fail
            showToast("Failed to start fake call: ${e.message}")
            
            // Hiển thị notification lỗi
            showErrorNotification("Failed to start fake call. Please try again.")
        }
    }
    
    /**
     * Hiển thị notification lỗi
     */
    private fun showErrorNotification(message: String) {
        val notification = NotificationCompat.Builder(appContext, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_phone)
            .setContentTitle("Fake Call Error")
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        
        notificationManager.notify(NOTIFICATION_ID + 1, notification)
    }
    
    /**
     * Hủy cuộc gọi giả định
     */
    fun cancelFakeCall() {
        if (countDownTimer != null) {
            countDownTimer?.cancel()
            countDownTimer = null
        }
        
        // Xóa notification
        cancelNotification()
        
        // Log analytics event
        AnalyticsHelper.logFakeCallCancelled()
        
        isFakeCallActive = false
        selectedContact = null
        countdownSeconds = 0
        Log.d(TAG, "Fake call cancelled")
    }
    
    /**
     * Kết thúc cuộc gọi giả định
     */
    fun endFakeCall() {
        // Hủy countdown timer nếu đang chạy
        countDownTimer?.cancel()
        countDownTimer = null
        
        // Xóa tất cả notification của fake call
        cancelNotification()
        // Xóa notification lỗi (nếu có)
        notificationManager.cancel(NOTIFICATION_ID + 1)
        
        isFakeCallActive = false
        selectedContact = null
        countdownSeconds = 0
        Log.d(TAG, "Fake call ended - All notifications dismissed")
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
