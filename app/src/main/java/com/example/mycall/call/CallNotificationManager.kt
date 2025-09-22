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
import com.example.mycall.MainActivity
import com.example.mycall.R
import com.example.mycall.ui.call.CallActivity

/**
 * CallNotificationManager để quản lý thông báo cuộc gọi
 */
class CallNotificationManager(private val context: Context) {
    
    private val notificationManager = NotificationManagerCompat.from(context)
    
    companion object {
        private const val CHANNEL_ID_INCOMING = "incoming_call_channel"
        private const val CHANNEL_ID_OUTGOING = "outgoing_call_channel"
        private const val NOTIFICATION_ID_INCOMING = 1001
        private const val NOTIFICATION_ID_OUTGOING = 1002
        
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
            
            notificationManager.createNotificationChannel(incomingChannel)
            notificationManager.createNotificationChannel(outgoingChannel)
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
        val intent = Intent(context, CallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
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
        val answerIntent = Intent(context, CallActivity::class.java).apply {
            putExtra("action", ACTION_ANSWER)
            putExtra("caller_number", callerNumber)
        }
        val answerPendingIntent = PendingIntent.getActivity(
            context,
            1,
            answerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        // Intent cho nút từ chối
        val declineIntent = Intent(context, CallActivity::class.java).apply {
            putExtra("action", ACTION_DECLINE)
            putExtra("caller_number", callerNumber)
        }
        val declinePendingIntent = PendingIntent.getActivity(
            context,
            2,
            declineIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(context, CHANNEL_ID_INCOMING)
            .setSmallIcon(R.drawable.ic_call)
            .setContentTitle("Cuộc gọi đến")
            .setContentText("$callerName ($simName)")
            .setSubText(callerNumber)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setFullScreenIntent(pendingIntent, true)
            .setContentIntent(pendingIntent)
            .addAction(
                R.drawable.ic_call,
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
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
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
            putExtra("action", ACTION_END_CALL)
            putExtra("caller_number", callerNumber)
        }
        val endCallPendingIntent = PendingIntent.getActivity(
            context,
            3,
            endCallIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(context, CHANNEL_ID_OUTGOING)
            .setSmallIcon(R.drawable.ic_call)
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
     * Ẩn tất cả thông báo cuộc gọi
     */
    fun hideAllCallNotifications() {
        hideIncomingCallNotification()
        hideOutgoingCallNotification()
    }
}