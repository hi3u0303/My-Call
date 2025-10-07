package com.example.mycall.call

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.mycall.R
import com.example.mycall.ui.call.CallActivity
import com.example.mycall.ui.call.IncomingCallActivity

/**
 * CallNotificationManager để quản lý thông báo cuộc gọi
 */
class CallNotificationManager(private val context: Context) {
    
    private val notificationManager = NotificationManagerCompat.from(context)
    
    companion object {
        private const val CHANNEL_ID_INCOMING = "incoming_call_channel"
        private const val CHANNEL_ID_OUTGOING = "outgoing_call_channel"
        private const val CHANNEL_ID_BLOCKED = "blocked_call_channel"
        private const val NOTIFICATION_ID_INCOMING = 1001
        private const val NOTIFICATION_ID_OUTGOING = 1002
        private const val NOTIFICATION_ID_BLOCKED = 1003
        
        private const val ACTION_ANSWER = "action_answer"
        private const val ACTION_DECLINE = "action_decline"
        private const val ACTION_END_CALL = "action_end_call"
    }
    
    init {
        createNotificationChannels()
    }
    
    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            
            // Channel cho cuộc gọi đến
            val incomingChannel = NotificationChannel(
                CHANNEL_ID_INCOMING,
                "Cuộc gọi đến",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Thông báo cuộc gọi đến"
                enableVibration(true)
                enableLights(true)
            }
            
            // Channel cho cuộc gọi đi
            val outgoingChannel = NotificationChannel(
                CHANNEL_ID_OUTGOING,
                "Cuộc gọi đi",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Thông báo cuộc gọi đi"
            }
            
            // Channel cho cuộc gọi bị chặn
            val blockedChannel = NotificationChannel(
                CHANNEL_ID_BLOCKED,
                "Cuộc gọi bị chặn",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Thông báo cuộc gọi bị chặn"
            }
            
            notificationManager.createNotificationChannel(incomingChannel)
            notificationManager.createNotificationChannel(outgoingChannel)
            notificationManager.createNotificationChannel(blockedChannel)
        }
    }
    
    /**
     * Hiển thị thông báo cuộc gọi đến
     */
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun showIncomingCallNotification(
        callerName: String,
        callerNumber: String,
        simName: String
    ) {
        val intent = Intent(context, IncomingCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or 
                   Intent.FLAG_ACTIVITY_CLEAR_TOP or 
                   Intent.FLAG_ACTIVITY_SINGLE_TOP or
                   Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT
            putExtra("caller_name", callerName)
            putExtra("caller_number", callerNumber)
            putExtra("call_type", "incoming")
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        // Intent cho nút trả lời
        val answerIntent = Intent(context, IncomingCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or 
                   Intent.FLAG_ACTIVITY_CLEAR_TOP or 
                   Intent.FLAG_ACTIVITY_SINGLE_TOP or
                   Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT
            putExtra("action", ACTION_ANSWER)
            putExtra("caller_number", callerNumber)
            putExtra("caller_name", callerName)
            putExtra("call_type", "incoming")
        }
        val answerPendingIntent = PendingIntent.getActivity(
            context,
            1,
            answerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        // Intent cho nút từ chối
        val declineIntent = Intent(context, IncomingCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or 
                   Intent.FLAG_ACTIVITY_CLEAR_TOP or 
                   Intent.FLAG_ACTIVITY_SINGLE_TOP or
                   Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT
            putExtra("action", ACTION_DECLINE)
            putExtra("caller_number", callerNumber)
            putExtra("caller_name", callerName)
            putExtra("call_type", "incoming")
        }
        val declinePendingIntent = PendingIntent.getActivity(
            context,
            2,
            declineIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(context, CHANNEL_ID_INCOMING)
            .setSmallIcon(R.drawable.ic_btn_call)
            .setContentTitle("Cuộc gọi đến")
            .setContentText("$callerName ($simName)")
            .setSubText(callerNumber)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setFullScreenIntent(pendingIntent, true)
            .setContentIntent(pendingIntent)
            .addAction(
                R.drawable.ic_btn_call,
                "Trả lời",
                answerPendingIntent
            )
            .addAction(
                R.drawable.ic_call_end,
                "Từ chối",
                declinePendingIntent
            )
            .setAutoCancel(false)
            .setOngoing(true)
            .setTimeoutAfter(30000) // Tự động ẩn sau 30 giây nếu không có phản hồi
            .build()
        
        if (hasNotificationPermission()) {
            notificationManager.notify(NOTIFICATION_ID_INCOMING, notification)
        }
    }
    
    /**
     * Hiển thị thông báo cuộc gọi đi
     */
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun showOutgoingCallNotification(
        callerName: String,
        callerNumber: String,
        simName: String
    ) {
        val intent = Intent(context, CallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("caller_name", callerName)
            putExtra("caller_number", callerNumber)
            putExtra("call_type", "outgoing")
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        // Intent cho nút kết thúc cuộc gọi
        val endCallIntent = Intent(context, CallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("action", ACTION_END_CALL)
            putExtra("caller_number", callerNumber)
            putExtra("caller_name", callerName)
            putExtra("call_type", "outgoing")
        }
        val endCallPendingIntent = PendingIntent.getActivity(
            context,
            3,
            endCallIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(context, CHANNEL_ID_OUTGOING)
            .setSmallIcon(R.drawable.ic_btn_call)
            .setContentTitle("Cuộc gọi đi")
            .setContentText("$callerName ($simName)")
            .setSubText(callerNumber)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setContentIntent(pendingIntent)
            .addAction(
                R.drawable.ic_call_end,
                "Kết thúc",
                endCallPendingIntent
            )
            .setAutoCancel(false)
            .setOngoing(true)
            .setTimeoutAfter(300000) // Tự động ẩn sau 5 phút nếu cuộc gọi không kết thúc
            .build()
        
        if (hasNotificationPermission()) {
            notificationManager.notify(NOTIFICATION_ID_OUTGOING, notification)
        }
    }
    
    /**
     * Kiểm tra có quyền hiển thị notification không
     */
    private fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }
    
    /**
     * Ẩn thông báo cuộc gọi đến
     */
    fun hideIncomingCallNotification() {
        notificationManager.cancel(NOTIFICATION_ID_INCOMING)
    }
    
    /**
     * Ẩn thông báo cuộc gọi đi
     */
    fun hideOutgoingCallNotification() {
        notificationManager.cancel(NOTIFICATION_ID_OUTGOING)
    }
    
    /**
     * Hiển thị thông báo cuộc gọi bị chặn
     */
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun showBlockedCallNotification(
        title: String,
        message: String,
        phoneNumber: String
    ) {
        val intent = Intent(context, CallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("caller_number", phoneNumber)
            putExtra("call_type", "blocked")
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(context, CHANNEL_ID_BLOCKED)
            .setSmallIcon(R.drawable.ic_call_end)
            .setContentTitle(title)
            .setContentText(message)
            .setSubText(phoneNumber)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setOngoing(false)
            .build()
        
        if (hasNotificationPermission()) {
            notificationManager.notify(NOTIFICATION_ID_BLOCKED, notification)
        }
    }
    
    /**
     * Ẩn thông báo cuộc gọi bị chặn
     */
    fun hideBlockedCallNotification() {
        notificationManager.cancel(NOTIFICATION_ID_BLOCKED)
    }
    
    /**
     * Ẩn tất cả thông báo cuộc gọi
     */
    fun hideAllCallNotifications() {
        hideIncomingCallNotification()
        hideOutgoingCallNotification()
        hideBlockedCallNotification()
    }
}