package com.example.mycall.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import androidx.annotation.RequiresApi

/**
 * Helper class để kiểm tra và quản lý notification settings
 */
object NotificationHelper {
    
    private const val TAG = "NotificationHelper"
    
    /**
     * Kiểm tra xem notification channel có bị tắt không
     */
    @RequiresApi(Build.VERSION_CODES.O)
    fun isNotificationChannelEnabled(context: Context, channelId: String): Boolean {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        
        return try {
            val channel = notificationManager.getNotificationChannel(channelId)
            when {
                channel == null -> {
                    Log.w(TAG, "Notification channel not found: $channelId")
                    false
                }
                channel.importance == NotificationManager.IMPORTANCE_NONE -> {
                    Log.w(TAG, "Notification channel is disabled: $channelId")
                    false
                }
                else -> {
                    Log.d(TAG, "Notification channel is enabled: $channelId (importance: ${channel.importance})")
                    true
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking notification channel: ${e.message}")
            false
        }
    }
    
    /**
     * Kiểm tra xem notifications có được bật không (tổng quát)
     */
    fun areNotificationsEnabled(context: Context): Boolean {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        
        return try {
            notificationManager.areNotificationsEnabled()
        } catch (e: Exception) {
            Log.e(TAG, "Error checking notifications enabled: ${e.message}")
            true // Default to true if can't check
        }
    }
    
    /**
     * Mở settings để người dùng bật notification channel
     */
    @RequiresApi(Build.VERSION_CODES.O)
    fun openNotificationChannelSettings(context: Context, channelId: String) {
        try {
            val intent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            Log.d(TAG, "Opening notification channel settings")
        } catch (e: Exception) {
            Log.e(TAG, "Error opening notification channel settings: ${e.message}")
            // Fallback: mở app notification settings
            openNotificationSettings(context)
        }
    }
    
    /**
     * Mở notification settings của app
     */
    fun openNotificationSettings(context: Context) {
        try {
            val intent = Intent().apply {
                when {
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                        action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    }
                    else -> {
                        action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                }
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            Log.d(TAG, "Opening app notification settings")
        } catch (e: Exception) {
            Log.e(TAG, "Error opening notification settings: ${e.message}")
        }
    }
    
    /**
     * Kiểm tra xem app có bị battery optimization không
     */
    fun isBatteryOptimizationEnabled(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            val packageName = context.packageName
            
            return try {
                val isIgnoring = powerManager.isIgnoringBatteryOptimizations(packageName)
                if (isIgnoring) {
                    Log.d(TAG, "Battery optimization is DISABLED (good for background service)")
                } else {
                    Log.w(TAG, "Battery optimization is ENABLED (may kill background service)")
                }
                !isIgnoring // Return true nếu optimization đang bật (bad)
            } catch (e: Exception) {
                Log.e(TAG, "Error checking battery optimization: ${e.message}")
                false
            }
        }
        return false // Android < 6.0 không có battery optimization
    }
    
    /**
     * Request disable battery optimization
     */
    fun requestDisableBatteryOptimization(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                Log.d(TAG, "Requesting to disable battery optimization")
            } catch (e: Exception) {
                Log.e(TAG, "Error requesting disable battery optimization: ${e.message}")
                // Fallback: mở battery optimization settings
                openBatteryOptimizationSettings(context)
            }
        }
    }
    
    /**
     * Mở battery optimization settings
     */
    fun openBatteryOptimizationSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                Log.d(TAG, "Opening battery optimization settings")
            } catch (e: Exception) {
                Log.e(TAG, "Error opening battery optimization settings: ${e.message}")
            }
        }
    }
    
    /**
     * Kiểm tra full screen intent permission (Android 14+)
     */
    fun canUseFullScreenIntent(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            return try {
                notificationManager.canUseFullScreenIntent()
            } catch (e: Exception) {
                Log.e(TAG, "Error checking full screen intent permission: ${e.message}")
                false
            }
        }
        return true // Android < 14 không cần check
    }
    
    /**
     * Request full screen intent permission (Android 14+)
     */
    fun requestFullScreenIntentPermission(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                    data = Uri.parse("package:${context.packageName}")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                Log.d(TAG, "Requesting full screen intent permission")
            } catch (e: Exception) {
                Log.e(TAG, "Error requesting full screen intent permission: ${e.message}")
            }
        }
    }
    
    /**
     * Kiểm tra tất cả settings và log kết quả
     */
    fun checkAllNotificationSettings(context: Context, channelId: String) {
        Log.d(TAG, "=== Checking Notification Settings ===")
        
        // 1. Notifications enabled
        val notificationsEnabled = areNotificationsEnabled(context)
        Log.d(TAG, "Notifications enabled: $notificationsEnabled")
        
        // 2. Notification channel (Android 8.0+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelEnabled = isNotificationChannelEnabled(context, channelId)
            Log.d(TAG, "Channel '$channelId' enabled: $channelEnabled")
        }
        
        // 3. Battery optimization
        val batteryOptimizationEnabled = isBatteryOptimizationEnabled(context)
        Log.d(TAG, "Battery optimization enabled (bad): $batteryOptimizationEnabled")
        
        // 4. Full screen intent (Android 14+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val canUseFullScreen = canUseFullScreenIntent(context)
            Log.d(TAG, "Can use full screen intent: $canUseFullScreen")
        }
        
        Log.d(TAG, "=== End Notification Settings ===")
    }
    
    /**
     * Kiểm tra và hiển thị warnings nếu có vấn đề
     */
    fun getNotificationIssues(context: Context, channelId: String): List<String> {
        val issues = mutableListOf<String>()
        
        // Check notifications enabled
        if (!areNotificationsEnabled(context)) {
            issues.add("Thông báo đã bị tắt cho ứng dụng này")
        }
        
        // Check notification channel (Android 8.0+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!isNotificationChannelEnabled(context, channelId)) {
                issues.add("Kênh thông báo cuộc gọi đã bị tắt")
            }
        }
        
        // Check battery optimization
        if (isBatteryOptimizationEnabled(context)) {
            issues.add("Tối ưu pin có thể kill service nền")
        }
        
        // Check full screen intent (Android 14+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (!canUseFullScreenIntent(context)) {
                issues.add("Không có quyền hiển thị full screen khi màn hình khóa")
            }
        }
        
        return issues
    }
}

