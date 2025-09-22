package com.example.mycall.debug

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telecom.TelecomManager
import android.util.Log
import androidx.annotation.RequiresApi

/**
 * Utility để kiểm tra trạng thái chi tiết của default dialer
 */
object DefaultDialerStatusChecker {
    
    private const val TAG = "DefaultDialerStatusChecker"
    
    /**
     * Kiểm tra xem ứng dụng có thể được đặt làm default dialer không
     */
    fun canBeSetAsDefaultDialer(context: Context): Boolean {
        Log.d(TAG, "=== CHECKING IF APP CAN BE SET AS DEFAULT DIALER ===")
        
        // 1. Kiểm tra permissions
        val hasAllPermissions = checkAllRequiredPermissions(context)
        Log.d(TAG, "Has all required permissions: $hasAllPermissions")
        
        // 2. Kiểm tra RoleManager (Android 10+)
        val canRequestRole = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            checkRoleManager(context)
        } else {
            true // Android cũ hơn không cần RoleManager
        }
        Log.d(TAG, "Can request ROLE_DIALER: $canRequestRole")
        
        // 3. Kiểm tra TelecomManager
        val canSetViaTelecom = checkTelecomManager(context)
        Log.d(TAG, "Can set via TelecomManager: $canSetViaTelecom")
        
        val result = hasAllPermissions && canRequestRole && canSetViaTelecom
        Log.d(TAG, "Overall result: $result")
        
        return result
    }
    
    private fun checkAllRequiredPermissions(context: Context): Boolean {
        val requiredPermissions = listOf(
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.ANSWER_PHONE_CALLS,
            Manifest.permission.MANAGE_OWN_CALLS,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.WRITE_CALL_LOG,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.READ_PHONE_NUMBERS
        )
        
        var allGranted = true
        requiredPermissions.forEach { permission ->
            val granted = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
            Log.d(TAG, "Permission $permission: ${if (granted) "GRANTED" else "DENIED"}")
            if (!granted) allGranted = false
        }
        
        return allGranted
    }
    
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun checkRoleManager(context: Context): Boolean {
        return try {
            val roleManager = context.getSystemService(RoleManager::class.java)
            val isAvailable = roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)
            val isHeld = roleManager.isRoleHeld(RoleManager.ROLE_DIALER)
            
            Log.d(TAG, "ROLE_DIALER available: $isAvailable")
            Log.d(TAG, "ROLE_DIALER held: $isHeld")
            
            isAvailable && !isHeld
        } catch (e: Exception) {
            Log.e(TAG, "Error checking RoleManager", e)
            false
        }
    }
    
    private fun checkTelecomManager(context: Context): Boolean {
        // Kiểm tra quyền trước khi truy cập
        if (context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "Cannot check TelecomManager: Missing READ_PHONE_STATE permission")
            return false
        }
        
        return try {
            val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            val currentDefault = telecomManager.defaultDialerPackage
            val isCurrentlyDefault = currentDefault == context.packageName
            
            Log.d(TAG, "Current default dialer: $currentDefault")
            Log.d(TAG, "Is currently default: $isCurrentlyDefault")
            
            !isCurrentlyDefault
        } catch (e: Exception) {
            Log.e(TAG, "Error checking TelecomManager", e)
            false
        }
    }
    
    /**
     * Lấy danh sách các vấn đề ngăn cản việc set default dialer
     */
    fun getBlockingIssues(context: Context): List<String> {
        val issues = mutableListOf<String>()
        
        // Kiểm tra permissions
        val requiredPermissions = listOf(
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.ANSWER_PHONE_CALLS,
            Manifest.permission.MANAGE_OWN_CALLS,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.WRITE_CALL_LOG,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.READ_PHONE_NUMBERS
        )
        
        requiredPermissions.forEach { permission ->
            if (context.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
                issues.add("Missing permission: $permission")
            }
        }
        
        // Kiểm tra RoleManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val roleManager = context.getSystemService(RoleManager::class.java)
                if (!roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) {
                    issues.add("ROLE_DIALER is not available on this device")
                } else if (roleManager.isRoleHeld(RoleManager.ROLE_DIALER)) {
                    issues.add("App already holds ROLE_DIALER")
                }
            } catch (e: Exception) {
                issues.add("Error accessing RoleManager: ${e.message}")
            }
        }
        
        // Kiểm tra TelecomManager (chỉ khi có quyền)
        if (context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
            try {
                val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
                if (telecomManager.defaultDialerPackage == context.packageName) {
                    issues.add("App is already the default dialer")
                }
            } catch (e: Exception) {
                issues.add("Error accessing TelecomManager: ${e.message}")
            }
        } else {
            issues.add("Cannot check TelecomManager: Missing READ_PHONE_STATE permission")
        }
        
        return issues
    }
    
    /**
     * Kiểm tra và log trạng thái chi tiết
     */
    fun logDetailedStatus(context: Context) {
        Log.d(TAG, "=== DETAILED DEFAULT DIALER STATUS ===")
        Log.d(TAG, "Package name: ${context.packageName}")
        Log.d(TAG, "Android version: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        
        val canBeSet = canBeSetAsDefaultDialer(context)
        Log.d(TAG, "Can be set as default dialer: $canBeSet")
        
        if (!canBeSet) {
            val issues = getBlockingIssues(context)
            Log.d(TAG, "Blocking issues:")
            issues.forEach { issue ->
                Log.d(TAG, "  - $issue")
            }
        }
        
        Log.d(TAG, "=== END DETAILED STATUS ===")
    }
}
