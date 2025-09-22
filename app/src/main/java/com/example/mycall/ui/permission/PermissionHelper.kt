package com.example.mycall.ui.permission

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * Helper class để quản lý permissions cho default dialer app
 */
object PermissionHelper {
    
    // Permissions cần thiết cho default dialer
    val REQUIRED_PERMISSIONS = arrayOf(
        Manifest.permission.CALL_PHONE,
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.ANSWER_PHONE_CALLS,
        Manifest.permission.MANAGE_OWN_CALLS,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.WRITE_CALL_LOG,
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.READ_PHONE_NUMBERS
    )
    
    // Permissions cho Android 13+
    val NOTIFICATION_PERMISSIONS = arrayOf(
        Manifest.permission.POST_NOTIFICATIONS
    )
    
    // Tất cả permissions cần thiết bao gồm cả notification
    val ALL_PERMISSIONS = REQUIRED_PERMISSIONS + NOTIFICATION_PERMISSIONS
    
    /**
     * Kiểm tra xem có tất cả permissions cần thiết không
     */
    fun hasAllRequiredPermissions(context: Context): Boolean {
        return REQUIRED_PERMISSIONS.all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
    }
    
    /**
     * Kiểm tra xem có permission notification không (Android 13+)
     */
    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true // Android cũ hơn không cần permission này
        }
    }
    
    /**
     * Kiểm tra xem có tất cả permissions bao gồm cả notification không
     */
    fun hasAllPermissionsIncludingNotifications(context: Context): Boolean {
        return hasAllRequiredPermissions(context) && hasNotificationPermission(context)
    }
    
    /**
     * Lấy danh sách permissions chưa được cấp
     */
    fun getMissingPermissions(context: Context): List<String> {
        return REQUIRED_PERMISSIONS.filter { permission ->
            ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED
        }
    }
    
    /**
     * Lấy danh sách permissions notification chưa được cấp
     */
    fun getMissingNotificationPermissions(context: Context): List<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            NOTIFICATION_PERMISSIONS.filter { permission ->
                ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED
            }
        } else {
            emptyList()
        }
    }
    
    /**
     * Request permissions cần thiết
     */
    fun requestRequiredPermissions(activity: Activity, requestCode: Int) {
        val missingPermissions = getMissingPermissions(activity)
        if (missingPermissions.isNotEmpty()) {
            ActivityCompat.requestPermissions(activity, missingPermissions.toTypedArray(), requestCode)
        }
    }
    
    /**
     * Request notification permissions
     */
    fun requestNotificationPermissions(activity: Activity, requestCode: Int) {
        val missingPermissions = getMissingNotificationPermissions(activity)
        if (missingPermissions.isNotEmpty()) {
            ActivityCompat.requestPermissions(activity, missingPermissions.toTypedArray(), requestCode)
        }
    }
    
    /**
     * Kiểm tra kết quả request permissions
     */
    fun isPermissionGranted(grantResults: IntArray): Boolean {
        return grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }
    }
    
    /**
     * Lấy thông báo lỗi chi tiết về permissions
     */
    fun getPermissionErrorInfo(context: Context): String {
        val missingPermissions = getMissingPermissions(context)
        val missingNotificationPermissions = getMissingNotificationPermissions(context)
        
        val errors = mutableListOf<String>()
        
        if (missingPermissions.isNotEmpty()) {
            errors.add("Missing required permissions:")
            missingPermissions.forEach { permission ->
                errors.add("  - $permission")
            }
        }
        
        if (missingNotificationPermissions.isNotEmpty()) {
            errors.add("Missing notification permissions:")
            missingNotificationPermissions.forEach { permission ->
                errors.add("  - $permission")
            }
        }
        
        return if (errors.isEmpty()) {
            "All required permissions are granted."
        } else {
            errors.joinToString("\n")
        }
    }
}
