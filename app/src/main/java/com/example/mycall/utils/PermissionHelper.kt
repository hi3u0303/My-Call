package com.example.mycall.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Helper class để kiểm tra và yêu cầu quyền
 */
object PermissionHelper {
    
    /**
     * Kiểm tra quyền cần thiết cho chặn cuộc gọi
     */
    fun hasBlockingPermissions(context: Context): Boolean {
        val permissions = getRequiredBlockingPermissions()
        return permissions.all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
    }
    
    /**
     * Lấy danh sách quyền cần thiết cho chặn cuộc gọi
     */
    fun getRequiredBlockingPermissions(): Array<String> {
        return arrayOf(
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.CALL_PHONE,
            Manifest.permission.ANSWER_PHONE_CALLS,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.READ_CONTACTS
        )
    }
    
    /**
     * Kiểm tra quyền cụ thể
     */
    fun hasPermission(context: Context, permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Kiểm tra quyền đọc số bị chặn (Android 7+)
     * Lưu ý: BlockedNumberContract không cần quyền đặc biệt
     */
    fun canReadBlockedNumbers(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            // BlockedNumberContract không cần quyền đặc biệt
            true
        } else {
            true // Không cần quyền trên Android cũ hơn
        }
    }
    
    /**
     * Kiểm tra quyền ghi số bị chặn (Android 7+)
     * Lưu ý: BlockedNumberContract không cần quyền đặc biệt
     */
    fun canWriteBlockedNumbers(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            // BlockedNumberContract không cần quyền đặc biệt
            true
        } else {
            true // Không cần quyền trên Android cũ hơn
        }
    }
    
    /**
     * Kiểm tra quyền call screening
     */
    fun hasCallScreeningPermission(context: Context): Boolean {
        return hasPermission(context, Manifest.permission.BIND_SCREENING_SERVICE)
    }
    
    /**
     * Kiểm tra quyền in-call service
     */
    fun hasInCallServicePermission(context: Context): Boolean {
        return hasPermission(context, Manifest.permission.BIND_INCALL_SERVICE)
    }
}
