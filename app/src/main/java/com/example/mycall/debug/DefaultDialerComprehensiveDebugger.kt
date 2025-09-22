package com.example.mycall.debug

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import android.provider.Settings
import android.telecom.TelecomManager
import android.util.Log
import androidx.annotation.RequiresPermission
import java.util.*

/**
 * Comprehensive debug utility để kiểm tra tất cả các thành phần cần thiết cho default dialer
 */
object DefaultDialerComprehensiveDebugger {
    
    private const val TAG = "DefaultDialerComprehensiveDebugger"
    
    /**
     * Kiểm tra toàn diện tất cả các thành phần cần thiết
     */
    fun comprehensiveDebug(context: Context): String {
        val report = StringBuilder()
        report.appendLine("=== COMPREHENSIVE DEFAULT DIALER DEBUG REPORT ===")
        report.appendLine("Timestamp: ${Date()}")
        report.appendLine("Android Version: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        report.appendLine("App Package: ${context.packageName}")
        report.appendLine()
        
        // 1. Kiểm tra permissions
        report.appendLine("1. PERMISSIONS CHECK:")
        report.appendLine(checkPermissions(context))
        report.appendLine()
        
        // 2. Kiểm tra metadata
        report.appendLine("2. METADATA CHECK:")
        report.appendLine(checkMetadata(context))
        report.appendLine()
        
        // 3. Kiểm tra intent filters
        report.appendLine("3. INTENT FILTERS CHECK:")
        report.appendLine(checkIntentFilters(context))
        report.appendLine()
        
        // 4. Kiểm tra services
        report.appendLine("4. SERVICES CHECK:")
        report.appendLine(checkServices(context))
        report.appendLine()
        
        // 5. Kiểm tra TelecomManager (chỉ khi có quyền)
        report.appendLine("5. TELECOM MANAGER CHECK:")
        if (context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
            report.appendLine(checkTelecomManager(context))
        } else {
            report.appendLine("  ❌ Cannot check TelecomManager: Missing READ_PHONE_STATE permission")
        }
        report.appendLine()
        
        // 6. Kiểm tra RoleManager
        report.appendLine("6. ROLE MANAGER CHECK:")
        report.appendLine(checkRoleManager(context))
        report.appendLine()
        
        // 7. Kiểm tra competitors
        report.appendLine("7. COMPETING DIALER APPS:")
        report.appendLine(checkCompetingDialers(context))
        report.appendLine()
        
        // 8. Recommendations
        report.appendLine("8. RECOMMENDATIONS:")
        report.appendLine(generateRecommendations(context))
        
        Log.d(TAG, report.toString())
        return report.toString()
    }
    
    private fun checkPermissions(context: Context): String {
        val requiredPermissions = listOf(
            android.Manifest.permission.CALL_PHONE,
            android.Manifest.permission.READ_PHONE_STATE,
            android.Manifest.permission.ANSWER_PHONE_CALLS,
            android.Manifest.permission.MANAGE_OWN_CALLS,
            android.Manifest.permission.READ_PHONE_NUMBERS,
            android.Manifest.permission.READ_CALL_LOG,
            android.Manifest.permission.WRITE_CALL_LOG,
            android.Manifest.permission.POST_NOTIFICATIONS
        )
        
        val result = StringBuilder()
        var allGranted = true
        
        requiredPermissions.forEach { permission ->
            val granted = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
            result.appendLine("  $permission: ${if (granted) "✅ GRANTED" else "❌ DENIED"}")
            if (!granted) allGranted = false
        }
        
        result.appendLine("  Overall: ${if (allGranted) "✅ ALL PERMISSIONS GRANTED" else "❌ SOME PERMISSIONS MISSING"}")
        return result.toString()
    }
    
    private fun checkMetadata(context: Context): String {
        val result = StringBuilder()
        
        try {
            val packageManager = context.packageManager
            val packageInfo = packageManager.getPackageInfo(context.packageName, PackageManager.GET_META_DATA)
            val metadata = packageInfo.applicationInfo?.metaData
            
            val requiredMetadata = listOf(
                "android.app.role.DIALER",
                "android.app.role.CALL_SCREENING",
                "android.app.role.EMERGENCY"
            )
            
            requiredMetadata.forEach { key ->
                val value = metadata?.getBoolean(key, false)
                result.appendLine("  $key: ${if (value == true) "✅ PRESENT" else "❌ MISSING"}")
            }
            
        } catch (e: Exception) {
            result.appendLine("  ❌ ERROR CHECKING METADATA: ${e.message}")
        }
        
        return result.toString()
    }
    
    private fun checkIntentFilters(context: Context): String {
        val result = StringBuilder()
        
        try {
            val packageManager = context.packageManager
            val packageInfo = packageManager.getPackageInfo(context.packageName, PackageManager.GET_ACTIVITIES)
            
            val mainActivity = packageInfo.activities?.find { it.name.contains("MainActivity") }
            if (mainActivity != null) {
                result.appendLine("  MainActivity found: ${mainActivity.name}")
                result.appendLine("  MainActivity exported: ${mainActivity.exported}")
                result.appendLine("  MainActivity enabled: ${mainActivity.enabled}")
            } else {
                result.appendLine("  ❌ MainActivity not found")
            }
            
        } catch (e: Exception) {
            result.appendLine("  ❌ ERROR CHECKING INTENT FILTERS: ${e.message}")
        }
        
        return result.toString()
    }
    
    private fun checkServices(context: Context): String {
        val result = StringBuilder()
        
        try {
            val packageManager = context.packageManager
            val packageInfo = packageManager.getPackageInfo(context.packageName, PackageManager.GET_SERVICES)
            
            val requiredServices = listOf(
                "CallService",
                "CallScreeningService"
            )
            
            packageInfo.services?.forEach { service ->
                val serviceName = service.name.substringAfterLast(".")
                result.appendLine("  $serviceName: ✅ PRESENT")
            }
            
            requiredServices.forEach { serviceName ->
                val found = packageInfo.services?.any { it.name.contains(serviceName) } ?: false
                if (!found) {
                    result.appendLine("  $serviceName: ❌ MISSING")
                }
            }
            
        } catch (e: Exception) {
            result.appendLine("  ❌ ERROR CHECKING SERVICES: ${e.message}")
        }
        
        return result.toString()
    }
    
    private fun checkTelecomManager(context: Context): String {
        val result = StringBuilder()
        
        // Kiểm tra quyền trước khi truy cập
        if (context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            result.appendLine("  ❌ Cannot access TelecomManager: Missing READ_PHONE_STATE permission")
            return result.toString()
        }
        
        try {
            val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            val defaultDialerPackage = telecomManager.defaultDialerPackage
            val isDefaultDialer = defaultDialerPackage == context.packageName
            
            result.appendLine("  Current default dialer: $defaultDialerPackage")
            result.appendLine("  Is this app default dialer: ${if (isDefaultDialer) "✅ YES" else "❌ NO"}")
            
            val phoneAccounts = telecomManager.callCapablePhoneAccounts
            result.appendLine("  Call capable phone accounts: ${phoneAccounts.size}")
            
        } catch (e: Exception) {
            result.appendLine("  ❌ ERROR CHECKING TELECOM MANAGER: ${e.message}")
        }
        
        return result.toString()
    }
    
    private fun checkRoleManager(context: Context): String {
        val result = StringBuilder()
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val roleManager = context.getSystemService(RoleManager::class.java)
                val isRoleAvailable = roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)
                val isRoleHeld = roleManager.isRoleHeld(RoleManager.ROLE_DIALER)
                
                result.appendLine("  ROLE_DIALER available: ${if (isRoleAvailable) "✅ YES" else "❌ NO"}")
                result.appendLine("  ROLE_DIALER held: ${if (isRoleHeld) "✅ YES" else "❌ NO"}")
                
                if (isRoleAvailable && !isRoleHeld) {
                    result.appendLine("  Can request ROLE_DIALER: ✅ YES")
                } else {
                    result.appendLine("  Can request ROLE_DIALER: ❌ NO")
                }
                
            } catch (e: Exception) {
                result.appendLine("  ❌ ERROR CHECKING ROLE MANAGER: ${e.message}")
            }
        } else {
            result.appendLine("  RoleManager not available on this Android version")
        }
        
        return result.toString()
    }
    
    private fun checkCompetingDialers(context: Context): String {
        val result = StringBuilder()
        
        try {
            val packageManager = context.packageManager
            val intent = Intent(Intent.ACTION_DIAL)
            val resolveInfos = packageManager.queryIntentActivities(intent, 0)
            
            result.appendLine("  Total dialer apps found: ${resolveInfos.size}")
            
            resolveInfos.forEach { resolveInfo ->
                val packageName = resolveInfo.activityInfo.packageName
                val appName = resolveInfo.loadLabel(packageManager).toString()
                val isDefault = packageName == context.packageName
                
                result.appendLine("    $appName ($packageName) ${if (isDefault) "✅ [THIS APP]" else ""}")
            }
            
        } catch (e: Exception) {
            result.appendLine("  ❌ ERROR CHECKING COMPETING DIALERS: ${e.message}")
        }
        
        return result.toString()
    }
    
    private fun generateRecommendations(context: Context): String {
        val result = StringBuilder()
        
        // Kiểm tra permissions
        val missingPermissions = mutableListOf<String>()
        val requiredPermissions = listOf(
            android.Manifest.permission.CALL_PHONE,
            android.Manifest.permission.READ_PHONE_STATE,
            android.Manifest.permission.ANSWER_PHONE_CALLS
        )
        
        requiredPermissions.forEach { permission ->
            if (context.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
                missingPermissions.add(permission)
            }
        }
        
        if (missingPermissions.isNotEmpty()) {
            result.appendLine("  ❌ Grant missing permissions: ${missingPermissions.joinToString(", ")}")
        }
        
        // Kiểm tra default dialer status (chỉ khi có quyền)
        if (context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
            try {
                val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
                if (telecomManager.defaultDialerPackage != context.packageName) {
                    result.appendLine("  ❌ Set app as default dialer in Settings > Apps > Default apps > Phone app")
                }
            } catch (e: Exception) {
                result.appendLine("  ❌ Cannot check default dialer status: ${e.message}")
            }
        } else {
            result.appendLine("  ❌ Cannot check default dialer status: Missing READ_PHONE_STATE permission")
        }
        
        // Kiểm tra RoleManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (!roleManager.isRoleHeld(RoleManager.ROLE_DIALER)) {
                result.appendLine("  ❌ Request ROLE_DIALER using RoleManager")
            }
        }
        
        if (result.isEmpty()) {
            result.appendLine("  ✅ All checks passed! App should be able to function as default dialer.")
        }
        
        return result.toString()
    }
}
