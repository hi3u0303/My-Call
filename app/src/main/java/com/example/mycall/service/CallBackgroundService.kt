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
import com.example.mycall.utils.NotificationHelper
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
        const val ACTION_ANSWER_CALL = "action_answer_call"
        const val ACTION_DECLINE_CALL = "action_decline_call"
        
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
    private var callState: Int = Call.STATE_NEW
    private var callStartTime: Long = 0
    private var isServiceRunning = false
    
    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "CallBackgroundService created")
        
        callManager = CallManager.getInstance()
        contactLookupHelper = ContactLookupHelper(this)
        
        // Tạo notification channel
        createNotificationChannel()
        
        // Kiểm tra notification settings
        checkNotificationSettings()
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
        callState = intent?.getIntExtra(EXTRA_CALL_STATE, Call.STATE_NEW) ?: Call.STATE_NEW
        
        // KHÔNG set callStartTime ở đây nữa
        // callStartTime sẽ được set trong observeCallState() khi state chuyển sang ACTIVE
        // Điều này đảm bảo timer chỉ bắt đầu khi cuộc gọi thực sự được trả lời
        
        Log.d(TAG, "Caller name: $callerName")
        Log.d(TAG, "Caller number: $callerNumber")
        Log.d(TAG, "Call state: $callState")
        Log.d(TAG, "Call start time will be set when call becomes ACTIVE")
        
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
                enableVibration(true)  // Enable vibration for incoming calls
                enableLights(true)      // Enable lights for incoming calls
                
                // setBypassDnd chỉ có trên API 26+
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    setBypassDnd(true)      // Bypass Do Not Disturb
                }
                setSound(null, null)    // We'll handle sound in notification
            }
            
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
            Log.d(TAG, "Notification channel created successfully with high importance")
        } else {
            Log.d(TAG, "Android version < O, notification channel not required")
        }
    }
    
    /**
     * Tạo notification cho cuộc gọi đang diễn ra hoặc cuộc gọi đến
     */
    private fun createCallNotification(): Notification {
        Log.d(TAG, "Creating call notification...")
        Log.d(TAG, "Caller name: $callerName")
        Log.d(TAG, "Caller number: $callerNumber")
        Log.d(TAG, "Call state: $callState")
        Log.d(TAG, "Call type: $callType")
        
        // Kiểm tra xem có phải cuộc gọi đến đang đổ chuông không
        val isIncomingRinging = (callType == "incoming" && callState == Call.STATE_RINGING)
        
        return if (isIncomingRinging) {
            createIncomingCallNotification()
        } else {
            createActiveCallNotification()
        }
    }
    
    /**
     * Tạo notification cho cuộc gọi đến (RINGING)
     */
    private fun createIncomingCallNotification(): Notification {
        Log.d(TAG, "Creating incoming call notification...")
        
        // Intent để mở IncomingCallActivity khi nhấn vào notification
        val openIncomingCallIntent = Intent(this, com.example.mycall.ui.call.IncomingCallActivity::class.java).apply {
            putExtra(EXTRA_CALLER_NAME, callerName)
            putExtra(EXTRA_CALLER_NUMBER, callerNumber)
            putExtra(EXTRA_CALL_STATE, Call.STATE_RINGING)
            putExtra("action", "open_from_notification")
            putExtra("call_type", "incoming")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        
        val openIncomingCallPendingIntent = PendingIntent.getActivity(
            this, 0, openIncomingCallIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        // Intent để trả lời cuộc gọi
        val answerIntent = Intent(this, CallBackgroundService::class.java).apply {
            action = ACTION_ANSWER_CALL
            putExtra(EXTRA_CALLER_NAME, callerName)
            putExtra(EXTRA_CALLER_NUMBER, callerNumber)
        }
        
        val answerPendingIntent = PendingIntent.getService(
            this, 2, answerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        // Intent để từ chối cuộc gọi
        val declineIntent = Intent(this, CallBackgroundService::class.java).apply {
            action = ACTION_DECLINE_CALL
        }
        
        val declinePendingIntent = PendingIntent.getService(
            this, 3, declineIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        // Tạo nội dung notification
        val contactInfo = contactLookupHelper.findContactInfo(callerNumber)
        val displayName = contactInfo.name ?: callerName ?: callerNumber ?: "Số lạ"
        val phoneNumber = callerNumber ?: "Không rõ"
        
        // Tạo notification builder cơ bản
        val notificationBuilder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Cuộc gọi đến")
            .setContentText(displayName)
            .setSubText(phoneNumber)
            .setSmallIcon(R.drawable.ic_phone)
            .setContentIntent(openIncomingCallPendingIntent)
            .addAction(
                R.drawable.ic_call_outgoing,
                "Từ chối",
                declinePendingIntent
            )
            .addAction(
                R.drawable.ic_phone,
                "Trả lời",
                answerPendingIntent
            )
            .setOngoing(true) // Không thể xóa - quan trọng nhất
            .setAutoCancel(false) // Không tự động ẩn khi click
            .setPriority(NotificationCompat.PRIORITY_MAX) // Ưu tiên cao nhất
            .setCategory(NotificationCompat.CATEGORY_CALL) // Category là CALL
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC) // Hiển thị trên lock screen
            .setFullScreenIntent(openIncomingCallPendingIntent, true) // Full screen intent
            .setDefaults(NotificationCompat.DEFAULT_ALL) // Âm thanh và rung
            .setDeleteIntent(null) // Không cho phép xóa bằng swipe
        
        // Thêm các thuộc tính chỉ có trên Android 8.0+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationBuilder.setTimeoutAfter(0) // Không timeout (API 26+)
            notificationBuilder.setColorized(true) // Màu sắc nổi bật (API 26+)
        }
        
        // Thêm foreground service behavior chỉ có trên Android 10+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            notificationBuilder.setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        }
        
        val notification = notificationBuilder.build()
            
        Log.d(TAG, "Incoming call notification created successfully")
        Log.d(TAG, "Display name: $displayName")
        Log.d(TAG, "Phone number: $phoneNumber")
        
        return notification
    }
    
    /**
     * Tạo notification cho cuộc gọi đang diễn ra (ACTIVE)
     */
    private fun createActiveCallNotification(): Notification {
        Log.d(TAG, "Creating active call notification...")
        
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
            "Calling..."  // Hiển thị "Calling..." thay vì "00:00" khi đang đổ chuông
        }
        
        // Tạo notification builder cơ bản
        val notificationBuilder = NotificationCompat.Builder(this, CHANNEL_ID)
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
            .setOngoing(true) // Không thể xóa - quan trọng nhất
            .setAutoCancel(false) // Không tự động ẩn khi click
            .setPriority(NotificationCompat.PRIORITY_HIGH) // Ưu tiên cao
            .setCategory(NotificationCompat.CATEGORY_CALL) // Category là CALL
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC) // Hiển thị trên lock screen
            .setFullScreenIntent(openCallPendingIntent, true) // Full screen intent
            // XÓA setShowWhen, setUsesChronometer, setChronometerCountDown để tránh timer tự động reset
            // Timer sẽ được hiển thị trong subText với format cố định
            .setDeleteIntent(null) // Không cho phép xóa bằng swipe
        
        // Thêm các thuộc tính chỉ có trên Android 8.0+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationBuilder.setTimeoutAfter(0) // Không timeout (API 26+)
            notificationBuilder.setColorized(true) // Màu sắc nổi bật (API 26+)
        }
        
        // Thêm foreground service behavior chỉ có trên Android 10+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            notificationBuilder.setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        }
        
        val notification = notificationBuilder.build()
            
        Log.d(TAG, "Active call notification created successfully")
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
            
            // Cập nhật callState cho notification
            when (state) {
                CallState.RINGING -> {
                    callState = Call.STATE_RINGING
                    Log.d(TAG, "Call ringing - Incoming call notification should be displayed")
                    if (isServiceRunning) {
                        updateNotification()
                    }
                }
                CallState.DISCONNECTED -> {
                    // Cuộc gọi kết thúc, dừng service và ẩn thông báo
                    Log.d(TAG, "Call disconnected - Stopping service and hiding notification")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                    } else {
                        @Suppress("DEPRECATION")
                        stopForeground(true)
                    }
                    stopSelf()
                }
                CallState.DIALING -> {
                    // Cuộc gọi đi đang đổ chuông - KHÔNG bắt đầu timer
                    callState = Call.STATE_DIALING
                    Log.d(TAG, "Call dialing - NOT starting timer yet, waiting for ACTIVE state")
                    // KHÔNG update notification ở đây để tránh reset timer
                    // KHÔNG set callStartTime ở đây
                }
                CallState.ACTIVE -> {
                    // Cập nhật notification khi cuộc gọi active
                    callState = Call.STATE_ACTIVE
                    
                    // CHỈ set callStartTime khi chuyển sang ACTIVE lần đầu (tránh reset timer)
                    if (callStartTime == 0L) {
                        callStartTime = System.currentTimeMillis()
                        Log.d(TAG, "Call active - Starting call timer at: $callStartTime")
                    } else {
                        Log.d(TAG, "Call active - Timer already running since: $callStartTime")
                    }
                    
                    if (isServiceRunning) {
                        Log.d(TAG, "Call active - Updating notification to active call")
                        updateNotification()
                    }
                }
                CallState.CONNECTING -> {
                    // Cập nhật notification khi cuộc gọi đang kết nối
                    callState = Call.STATE_CONNECTING
                    if (isServiceRunning) {
                        Log.d(TAG, "Call connecting - Updating notification")
                        updateNotification()
                    }
                }
                CallState.HOLDING -> {
                    // Cập nhật notification khi cuộc gọi bị tạm dừng
                    callState = Call.STATE_HOLDING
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
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                } else {
                    @Suppress("DEPRECATION")
                    stopForeground(true)
                }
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
            ACTION_ANSWER_CALL -> {
                Log.d(TAG, "Answer call action received from notification")
                // Trả lời cuộc gọi
                callManager.answerCall()
                // Ẩn thông báo cuộc gọi đến và mở IncomingCallActivity
                // IncomingCallActivity sẽ tự động chuyển sang CallActivity khi cuộc gọi được trả lời
                val answerCallIntent = Intent(this, com.example.mycall.ui.call.IncomingCallActivity::class.java).apply {
                    putExtra(EXTRA_CALLER_NAME, callerName)
                    putExtra(EXTRA_CALLER_NUMBER, callerNumber)
                    putExtra(EXTRA_CALL_STATE, Call.STATE_ACTIVE)
                    putExtra("action", "action_answer")
                    putExtra("call_type", "incoming")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                startActivity(answerCallIntent)
            }
            ACTION_DECLINE_CALL -> {
                Log.d(TAG, "Decline call action received from notification")
                // Từ chối cuộc gọi
                callManager.rejectCall()
                // Ẩn thông báo và dừng service
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                } else {
                    @Suppress("DEPRECATION")
                    stopForeground(true)
                }
                stopSelf()
            }
        }
    }
    
    /**
     * Kiểm tra notification settings và battery optimization
     */
    private fun checkNotificationSettings() {
        Log.d(TAG, "Checking notification settings...")
        
        try {
            // Kiểm tra tất cả settings
            NotificationHelper.checkAllNotificationSettings(this, CHANNEL_ID)
            
            // Lấy danh sách vấn đề
            val issues = NotificationHelper.getNotificationIssues(this, CHANNEL_ID)
            
            if (issues.isNotEmpty()) {
                Log.w(TAG, "Found ${issues.size} notification issue(s):")
                issues.forEachIndexed { index, issue ->
                    Log.w(TAG, "  ${index + 1}. $issue")
                }
                
                // Log cách khắc phục
                Log.w(TAG, "To fix these issues:")
                if (!NotificationHelper.areNotificationsEnabled(this)) {
                    Log.w(TAG, "  - Enable notifications in app settings")
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    if (!NotificationHelper.isNotificationChannelEnabled(this, CHANNEL_ID)) {
                        Log.w(TAG, "  - Enable notification channel: $CHANNEL_NAME")
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    if (!NotificationHelper.canUseFullScreenIntent(this)) {
                        Log.w(TAG, "  - Grant USE_FULL_SCREEN_INTENT permission")
                    }
                }
            } else {
                Log.d(TAG, "✅ All notification settings are optimal!")
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error checking notification settings", e)
        }
    }
}
