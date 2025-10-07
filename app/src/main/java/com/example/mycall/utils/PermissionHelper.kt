package com.example.mycall.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

/**
 * Helper class để kiểm tra và yêu cầu quyền
 */
class PermissionHelper(private val context: Context) {
    
    companion object {
        const val TAG = "PermissionHelper"
        
        // Danh sách quyền cần thiết cho SIM contacts
        val REQUIRED_PERMISSIONS = arrayOf(
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.WRITE_CONTACTS
        )
        
        // Quyền cần thiết cho dialer
        val DIALER_PERMISSIONS = arrayOf(
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.READ_CONTACTS
        )
    }
    
    /**
     * Kiểm tra quyền READ_PHONE_STATE
     */
    fun hasPhoneStatePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context, 
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Kiểm tra quyền READ_CONTACTS
     */
    fun hasContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context, 
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Kiểm tra quyền WRITE_CONTACTS
     */
    fun hasWriteContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context, 
            Manifest.permission.WRITE_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Kiểm tra quyền CALL_PHONE
     */
    fun hasCallPhonePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context, 
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Kiểm tra quyền READ_CALL_LOG
     */
    fun hasCallLogPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context, 
            Manifest.permission.READ_CALL_LOG
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Kiểm tra tất cả quyền cần thiết cho SIM contacts
     */
    fun hasAllSIMContactsPermissions(): Boolean {
        return hasPhoneStatePermission() && hasContactsPermission() && hasWriteContactsPermission()
    }
    
    /**
     * Kiểm tra tất cả quyền cần thiết cho dialer
     */
    fun hasAllDialerPermissions(): Boolean {
        return hasPhoneStatePermission() && hasCallPhonePermission() && 
               hasCallLogPermission() && hasContactsPermission()
    }
    
    /**
     * Lấy danh sách quyền chưa được cấp
     */
    fun getMissingPermissions(permissions: Array<String>): List<String> {
        return permissions.filter { permission ->
            ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED
        }
    }
    
    /**
     * Lấy danh sách quyền SIM contacts chưa được cấp
     */
    fun getMissingSIMContactsPermissions(): List<String> {
        return getMissingPermissions(REQUIRED_PERMISSIONS)
    }
    
    /**
     * Lấy danh sách quyền dialer chưa được cấp
     */
    fun getMissingDialerPermissions(): List<String> {
        return getMissingPermissions(DIALER_PERMISSIONS)
    }
    
    /**
     * Kiểm tra xem có cần yêu cầu quyền không
     */
    fun needsPermissionRequest(permissions: Array<String>): Boolean {
        return getMissingPermissions(permissions).isNotEmpty()
    }
    
    /**
     * Kiểm tra xem có cần yêu cầu quyền SIM contacts không
     */
    fun needsSIMContactsPermissionRequest(): Boolean {
        return needsPermissionRequest(REQUIRED_PERMISSIONS)
    }
    
    /**
     * Kiểm tra xem có cần yêu cầu quyền dialer không
     */
    fun needsDialerPermissionRequest(): Boolean {
        return needsPermissionRequest(DIALER_PERMISSIONS)
    }
    
    /**
     * Lấy thông tin chi tiết về quyền
     */
    fun getPermissionStatus(): PermissionStatus {
        return PermissionStatus(
            hasPhoneState = hasPhoneStatePermission(),
            hasContacts = hasContactsPermission(),
            hasWriteContacts = hasWriteContactsPermission(),
            hasCallPhone = hasCallPhonePermission(),
            hasCallLog = hasCallLogPermission(),
            missingSIMContactsPermissions = getMissingSIMContactsPermissions(),
            missingDialerPermissions = getMissingDialerPermissions()
        )
    }
    
    /**
     * Data class chứa trạng thái quyền
     */
    data class PermissionStatus(
        val hasPhoneState: Boolean,
        val hasContacts: Boolean,
        val hasWriteContacts: Boolean,
        val hasCallPhone: Boolean,
        val hasCallLog: Boolean,
        val missingSIMContactsPermissions: List<String>,
        val missingDialerPermissions: List<String>
    ) {
        val hasAllSIMContactsPermissions: Boolean
            get() = hasPhoneState && hasContacts && hasWriteContacts
        
        val hasAllDialerPermissions: Boolean
            get() = hasPhoneState && hasCallPhone && hasCallLog && hasContacts
    }
}