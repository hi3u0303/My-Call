package com.example.mycall.debug

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.telecom.TelecomManager
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission

/**
 * Debug utility để kiểm tra trạng thái default dialer
 */
object DefaultDialerDebugger {
    
    private const val TAG = "DefaultDialerDebugger"
    
    /**
     * Kiểm tra và log tất cả thông tin về default dialer
     */
    fun debugDefaultDialerStatus(context: Context) {
        Log.d(TAG, "=== DEFAULT DIALER DEBUG INFO ===")
        
        // 1. Kiểm tra package name
        val packageName = context.packageName
        Log.d(TAG, "App package name: $packageName")
        
        // 2. Kiểm tra permissions
        debugPermissions(context)
        
        // 3. Kiểm tra TelecomManager (chỉ khi có quyền)
        if (context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
            debugTelecomManager(context)
        } else {
            Log.w(TAG, "Cannot access TelecomManager: Missing READ_PHONE_STATE permission")
        }
        
        // 4. Kiểm tra RoleManager (Android 10+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            debugRoleManager(context)
        }
        
        // 5. Kiểm tra intent filters
        debugIntentFilters(context)
        
        Log.d(TAG, "=== END DEBUG INFO ===")
    }
    
    private fun debugPermissions(context: Context) {
        Log.d(TAG, "--- PERMISSIONS ---")
        
        val permissions = listOf(
            android.Manifest.permission.CALL_PHONE,
            android.Manifest.permission.READ_PHONE_STATE,
            android.Manifest.permission.ANSWER_PHONE_CALLS,
            android.Manifest.permission.MANAGE_OWN_CALLS,
            android.Manifest.permission.READ_PHONE_NUMBERS,
            android.Manifest.permission.READ_CALL_LOG,
            android.Manifest.permission.WRITE_CALL_LOG,
            android.Manifest.permission.POST_NOTIFICATIONS
        )
        
        permissions.forEach { permission ->
            val granted = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
            Log.d(TAG, "$permission: ${if (granted) "GRANTED" else "DENIED"}")
        }
    }
    
    private fun debugTelecomManager(context: Context) {
        Log.d(TAG, "--- TELECOM MANAGER ---")
        
        // Kiểm tra quyền trước khi truy cập
        if (context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "Cannot access TelecomManager: Missing READ_PHONE_STATE permission")
            return
        }
        
        try {
            val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            val defaultDialerPackage = telecomManager.defaultDialerPackage
            val isDefaultDialer = defaultDialerPackage == context.packageName
            
            Log.d(TAG, "Current default dialer package: $defaultDialerPackage")
            Log.d(TAG, "Is this app default dialer: $isDefaultDialer")
            
            // Kiểm tra call capable phone accounts
            val phoneAccounts = telecomManager.callCapablePhoneAccounts
            Log.d(TAG, "Call capable phone accounts count: ${phoneAccounts.size}")
            phoneAccounts.forEachIndexed { index, account ->
                Log.d(TAG, "Phone account $index: ${account.id} - ${account.componentName}")
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error accessing TelecomManager", e)
        }
    }
    
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun debugRoleManager(context: Context) {
        Log.d(TAG, "--- ROLE MANAGER ---")
        
        try {
            val roleManager = context.getSystemService(RoleManager::class.java)
            
            val isRoleAvailable = roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)
            val isRoleHeld = roleManager.isRoleHeld(RoleManager.ROLE_DIALER)
            
            Log.d(TAG, "ROLE_DIALER available: $isRoleAvailable")
            Log.d(TAG, "ROLE_DIALER held: $isRoleHeld")
            
            if (isRoleAvailable && !isRoleHeld) {
                Log.d(TAG, "App can request ROLE_DIALER")
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error accessing RoleManager", e)
        }
    }
    
    private fun debugIntentFilters(context: Context) {
        Log.d(TAG, "--- INTENT FILTERS ---")
        
        try {
            val packageManager = context.packageManager
            val packageInfo = packageManager.getPackageInfo(context.packageName, PackageManager.GET_ACTIVITIES)
            
            Log.d(TAG, "Activities count: ${packageInfo.activities?.size ?: 0}")
            
            packageInfo.activities?.forEach { activityInfo ->
                if (activityInfo.name.contains("MainActivity")) {
                    Log.d(TAG, "MainActivity found: ${activityInfo.name}")
                    Log.d(TAG, "MainActivity exported: ${activityInfo.exported}")
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error accessing package info", e)
        }
    }
    
    /**
     * Kiểm tra xem có thể request làm default dialer không
     */
    fun canRequestDefaultDialer(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            roleManager.isRoleAvailable(RoleManager.ROLE_DIALER) && 
            !roleManager.isRoleHeld(RoleManager.ROLE_DIALER)
        } else {
            // Cho Android cũ hơn, kiểm tra qua TelecomManager (cần quyền)
            if (context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
                try {
                    val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
                    telecomManager.defaultDialerPackage != context.packageName
                } catch (e: Exception) {
                    Log.e(TAG, "Error checking TelecomManager for legacy Android", e)
                    false
                }
            } else {
                Log.w(TAG, "Cannot check default dialer status on legacy Android: Missing READ_PHONE_STATE permission")
                false
            }
        }
    }
    
    /**
     * Lấy thông báo lỗi chi tiết
     */
    fun getDetailedErrorInfo(context: Context): String {
        val errors = mutableListOf<String>()
        
        // Kiểm tra permissions
        val requiredPermissions = listOf(
            android.Manifest.permission.CALL_PHONE,
            android.Manifest.permission.READ_PHONE_STATE,
            android.Manifest.permission.ANSWER_PHONE_CALLS,
            android.Manifest.permission.MANAGE_OWN_CALLS,
            android.Manifest.permission.READ_CALL_LOG,
            android.Manifest.permission.WRITE_CALL_LOG
        )
        
        requiredPermissions.forEach { permission ->
            if (context.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
                errors.add("Missing permission: $permission")
            }
        }
        
        // Kiểm tra default dialer status (chỉ khi có quyền READ_PHONE_STATE)
        if (context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
            try {
                val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
                if (telecomManager.defaultDialerPackage != context.packageName) {
                    errors.add("App is not default dialer. Current: ${telecomManager.defaultDialerPackage}")
                }
            } catch (e: Exception) {
                errors.add("Cannot check default dialer status: ${e.message}")
            }
        } else {
            errors.add("Cannot check default dialer status: Missing READ_PHONE_STATE permission")
        }
        
        // Kiểm tra RoleManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (!roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) {
                errors.add("ROLE_DIALER is not available on this device")
            }
        }
        
        return if (errors.isEmpty()) {
            "No errors found. App should be able to function as default dialer."
        } else {
            errors.joinToString("\n")
        }
    }
}
