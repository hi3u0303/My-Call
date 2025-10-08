package com.example.mycall.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.telecom.Call
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.mycall.R
import com.example.mycall.call.CallManager
import com.example.mycall.call.CallState
import com.example.mycall.ui.call.CallActivity
import com.example.mycall.utils.ContactLookupHelper
import com.example.mycall.data.ContactInfo

/**
 * Service để duy trì cuộc gọi khi ứng dụng bị đóng
 * Service này sẽ chạy trong background và hiển thị notification cuộc gọi
 */
class CallBackgroundService : Service() {
    
    companion object {
        private const val TAG = "CallBackgroundService"
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "call_background_channel"
        private const val CHANNEL_NAME = "Cuộc gọi đang diễn ra"
        
        // Actions cho notification
        const val ACTION_END_CALL = "action_end_call"
        const val ACTION_OPEN_CALL = "action_open_call"
        
        // Extras
        const val EXTRA_CALLER_NAME = "caller_name"
        const val EXTRA_CALLER_NUMBER = "caller_number"
        const val EXTRA_CALL_STATE = "call_state"
        const val EXTRA_CALL_TYPE = "call_type" // "incoming" hoặc "outgoing"
    }
    
    private lateinit var callManager: CallManager
    private lateinit var contactLookupHelper: ContactLookupHelper
    private var callerName: String? = null
    private var callerNumber: String? = null
    private var callType: String? = null // "incoming" hoặc "outgoing"
    private var callStartTime: Long = 0
    private var isServiceRunning = false
    
    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "CallBackgroundService created")
        
        callManager = CallManager.getInstance()
        contactLookupHelper = ContactLookupHelper(this)
        
        // Tạo notification channel
        createNotificationChannel()
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "CallBackgroundService started")
        Log.d(TAG, "Intent: $intent")
        Log.d(TAG, "Intent action: ${intent?.action}")
        
        // Xử lý action từ notification
        if (intent?.action != null) {
            Log.d(TAG, "Handling notification action: ${intent.action}")
            handleNotificationAction(intent)
            return START_NOT_STICKY
        }
        
        // Lấy thông tin cuộc gọi từ intent
        callerName = intent?.getStringExtra(EXTRA_CALLER_NAME)
        callerNumber = intent?.getStringExtra(EXTRA_CALLER_NUMBER)
        callType = intent?.getStringExtra(EXTRA_CALL_TYPE)
        callStartTime = System.currentTimeMillis()
        
        Log.d(TAG, "Caller name: $callerName")
        Log.d(TAG, "Caller number: $callerNumber")
        Log.d(TAG, "Call start time: $callStartTime")
        
        // Bắt đầu foreground service với notification
        try {
            Log.d(TAG, "Starting foreground service...")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(NOTIFICATION_ID, createCallNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                startForeground(NOTIFICATION_ID, createCallNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL)
            } else {
                startForeground(NOTIFICATION_ID, createCallNotification())
            }
            Log.d(TAG, "Foreground service started successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start foreground service", e)
        }
        
        // Theo dõi trạng thái cuộc gọi
        observeCallState()
        
        isServiceRunning = true
        
        return START_STICKY // Service sẽ được khởi động lại nếu bị kill
    }
    
    /**
     * Test method để kiểm tra notification
     */
    fun testNotification() {
        Log.d(TAG, "Testing notification...")
        try {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val testNotification = createCallNotification()
            notificationManager.notify(NOTIFICATION_ID, testNotification)
            Log.d(TAG, "Test notification sent successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send test notification", e)
        }
    }
    
    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
    
    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "CallBackgroundService destroyed")
        isServiceRunning = false
    }
    
    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        Log.d(TAG, "App task removed - Service continues running in background")
        // Service sẽ tiếp tục chạy với notification
        // Không cần làm gì đặc biệt vì service đã chạy foreground
        
        // Đảm bảo notification vẫn hiển thị khi activity bị ẩn
        try {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val notification = createCallNotification()
            notificationManager.notify(NOTIFICATION_ID, notification)
            Log.d(TAG, "Notification updated after activity hidden")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update notification after activity hidden", e)
        }
    }
    
    /**
     * Tạo notification channel cho Android 8.0+
     */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Log.d(TAG, "Creating notification channel...")
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Hiển thị thông báo cuộc gọi đang diễn ra"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(false)
                enableLights(false)
            }
            
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
            Log.d(TAG, "Notification channel created successfully")
        } else {
            Log.d(TAG, "Android version < O, no notification channel needed")
        }
    }
    
    /**
     * Tạo notification cho cuộc gọi đang diễn ra
     */
    private fun createCallNotification(): Notification {
        Log.d(TAG, "Creating call notification...")
        Log.d(TAG, "Caller name: $callerName")
        Log.d(TAG, "Caller number: $callerNumber")
        
        // Intent để mở activity phù hợp khi nhấn vào notification
        val openCallIntent = createOpenCallIntent()
        
        val openCallPendingIntent = PendingIntent.getActivity(
            this, 0, openCallIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        // Intent để kết thúc cuộc gọi
        val endCallIntent = Intent(this, CallBackgroundService::class.java).apply {
            action = ACTION_END_CALL
        }
        
        val endCallPendingIntent = PendingIntent.getService(
            this, 1, endCallIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        // Tạo nội dung notification
        val contactInfo = contactLookupHelper.findContactInfo(callerNumber)
        val displayName = contactInfo.name ?: callerName ?: callerNumber ?: "Unknown"
        val phoneNumber = callerNumber ?: "Unknown number"
        
        // Tính thời gian cuộc gọi
        val callDuration = if (callStartTime > 0) {
            val elapsedTime = System.currentTimeMillis() - callStartTime
            val seconds = (elapsedTime / 1000).toInt()
            val minutes = seconds / 60
            val remainingSeconds = seconds % 60
            String.format("%02d:%02d", minutes, remainingSeconds)
        } else {
            "00:00"
        }
        
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Cuộc gọi đang diễn ra")
            .setContentText("$displayName - $phoneNumber")
            .setSubText("Thời gian: $callDuration")
            .setSmallIcon(R.drawable.ic_phone)
            .setContentIntent(openCallPendingIntent)
            .addAction(
                R.drawable.ic_call_outgoing,
                "Kết thúc",
                endCallPendingIntent
            )
            .addAction(
                R.drawable.ic_phone,
                "Mở cuộc gọi",
                openCallPendingIntent
            )
            .setOngoing(true)
            .setAutoCancel(false)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(openCallPendingIntent, true)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(false)
            .build()
            
        Log.d(TAG, "Notification created successfully")
        Log.d(TAG, "Display name: $displayName")
        Log.d(TAG, "Phone number: $phoneNumber")
        Log.d(TAG, "Call duration: $callDuration")
        
        return notification
    }
    
    /**
     * Theo dõi trạng thái cuộc gọi
     */
    private fun observeCallState() {
        callManager.callState.observeForever { state ->
            Log.d(TAG, "Call state changed: $state")
            
            when (state) {
                CallState.DISCONNECTED -> {
                    // Cuộc gọi kết thúc, dừng service và ẩn thông báo
                    Log.d(TAG, "Call disconnected - Stopping service and hiding notification")
                    stopForeground(true)
                    stopSelf()
                }
                CallState.ACTIVE -> {
                    // Cập nhật notification khi cuộc gọi active
                    if (isServiceRunning) {
                        Log.d(TAG, "Call active - Updating notification")
                        updateNotification()
                    }
                }
                CallState.CONNECTING -> {
                    // Cập nhật notification khi cuộc gọi đang kết nối
                    if (isServiceRunning) {
                        Log.d(TAG, "Call connecting - Updating notification")
                        updateNotification()
                    }
                }
                CallState.HOLDING -> {
                    // Cập nhật notification khi cuộc gọi bị tạm dừng
                    if (isServiceRunning) {
                        Log.d(TAG, "Call holding - Updating notification")
                        updateNotification()
                    }
                }
                else -> {
                    // Các trạng thái khác - KHÔNG ẩn thông báo
                    Log.d(TAG, "Call in state: $state - Notification remains visible")
                }
            }
        }
    }
    
    /**
     * Cập nhật notification hiện tại
     */
    private fun updateNotification() {
        try {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val updatedNotification = createCallNotification()
            notificationManager.notify(NOTIFICATION_ID, updatedNotification)
            Log.d(TAG, "Notification updated successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update notification", e)
        }
    }
    
    /**
     * Tạo intent để mở activity phù hợp dựa trên loại cuộc gọi
     */
    private fun createOpenCallIntent(): Intent {
        val callState = callManager.callState.value ?: CallState.ACTIVE
        
        Log.d(TAG, "Creating open call intent - Call type: $callType, Call state: $callState")
        
        return when (callType) {
            "incoming" -> {
                // Nếu là cuộc gọi đến và đang trong trạng thái RINGING, mở IncomingCallActivity
                if (callState == CallState.RINGING) {
                    Log.d(TAG, "Opening IncomingCallActivity for ringing call")
                    Intent(this, com.example.mycall.ui.call.IncomingCallActivity::class.java).apply {
                        putExtra(EXTRA_CALLER_NAME, callerName)
                        putExtra(EXTRA_CALLER_NUMBER, callerNumber)
                        putExtra(EXTRA_CALL_STATE, Call.STATE_RINGING)
                        putExtra("action", "open_from_notification")
                        putExtra("call_type", "incoming")
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                } else {
                    // Nếu cuộc gọi đến đã được trả lời, mở CallActivity
                    Log.d(TAG, "Opening CallActivity for answered incoming call")
                    Intent(this, com.example.mycall.ui.call.CallActivity::class.java).apply {
                        putExtra(EXTRA_CALLER_NAME, callerName)
                        putExtra(EXTRA_CALLER_NUMBER, callerNumber)
                        putExtra(EXTRA_CALL_STATE, Call.STATE_ACTIVE)
                        putExtra("action", "open_from_notification")
                        putExtra("call_type", "incoming")
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                }
            }
            else -> {
                // Cuộc gọi đi hoặc không xác định, mở CallActivity
                Log.d(TAG, "Opening CallActivity for outgoing call")
                Intent(this, com.example.mycall.ui.call.CallActivity::class.java).apply {
                    putExtra(EXTRA_CALLER_NAME, callerName)
                    putExtra(EXTRA_CALLER_NUMBER, callerNumber)
                    putExtra(EXTRA_CALL_STATE, Call.STATE_ACTIVE)
                    putExtra("action", "open_from_notification")
                    putExtra("call_type", "outgoing")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
            }
        }
    }
    
    /**
     * Xử lý các action từ notification
     */
    private fun handleNotificationAction(intent: Intent?) {
        when (intent?.action) {
            ACTION_END_CALL -> {
                Log.d(TAG, "End call action received")
                callManager.endCall()
                stopForeground(true)
                stopSelf()
            }
            ACTION_OPEN_CALL -> {
                Log.d(TAG, "Open call action received")
                val openCallIntent = Intent(this, CallActivity::class.java).apply {
                    putExtra(EXTRA_CALLER_NAME, callerName)
                    putExtra(EXTRA_CALLER_NUMBER, callerNumber)
                    putExtra(EXTRA_CALL_STATE, Call.STATE_ACTIVE)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                startActivity(openCallIntent)
            }
        }
    }
}
