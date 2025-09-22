package com.example.mycall.call

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.util.Log
import androidx.annotation.RequiresPermission
import androidx.core.content.ContextCompat
import com.example.mycall.data.sim.SIMAccount
import com.example.mycall.data.sim.SIMHelper
import com.example.mycall.ui.call.CallActivity

/**
 * CallOutgoingManager để quản lý cuộc gọi đi
 */
class CallOutgoingManager(private val context: Context) {
    
    private val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
    private val simHelper = SIMHelper(context)
    private val callNotificationManager = CallNotificationManager(context)
    
    /**
     * Thực hiện cuộc gọi đi
     */
    fun makeOutgoingCall(
        phoneNumber: String,
        callerDisplayName: String? = null,
        simAccount: SIMAccount? = null
    ): Boolean {
        return try {
            Log.d(TAG, "Making outgoing call to: $phoneNumber")
            
            // Kiểm tra quyền
            if (!hasCallPermission()) {
                Log.e(TAG, "Missing CALL_PHONE permission")
                return false
            }
            
            // Kiểm tra default dialer
            if (!isDefaultDialer()) {
                Log.e(TAG, "App is not default dialer")
                return false
            }
            
            // Chuẩn bị URI
            val uri = Uri.parse("tel:$phoneNumber")
            
            // Chuẩn bị Bundle với thông tin SIM
            val extras = Bundle().apply {
                if (simAccount != null && simAccount.subscriptionId != -1) {
                    // Lấy PhoneAccountHandle phù hợp với SIM account
                    val phoneAccountHandle = getPhoneAccountHandleForSIM(simAccount)
                    
                    if (phoneAccountHandle != null) {
                        putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, phoneAccountHandle)
                        Log.d(TAG, "Using PhoneAccountHandle: ${phoneAccountHandle.id} for SIM ${simAccount.subscriptionId}")
                    } else {
                        Log.w(TAG, "No PhoneAccountHandle found for SIM ${simAccount.subscriptionId}")
                    }
                }
                if (callerDisplayName != null) {
                    putString(TelecomManager.EXTRA_OUTGOING_CALL_EXTRAS, callerDisplayName)
                }
            }
            
            
            // Thực hiện cuộc gọi
            telecomManager.placeCall(uri, extras)
            
            // Hiển thị thông báo cuộc gọi đi
            showOutgoingCallNotification(phoneNumber, callerDisplayName, simAccount)
            
            // Lưu SIM đã sử dụng
            if (simAccount != null) {
                simHelper.saveCustomSIM(phoneNumber, simAccount)
            }
            
            Log.d(TAG, "Outgoing call initiated successfully")
            true
            
        } catch (e: SecurityException) {
            Log.e(TAG, "Security exception when making call", e)
            false
        } catch (e: Exception) {
            Log.e(TAG, "Error making outgoing call", e)
            false
        }
    }
    
    /**
     * Thực hiện cuộc gọi đi với dialog xác nhận
     */
    fun makeOutgoingCallWithConfirmation(
        phoneNumber: String,
        callerDisplayName: String? = null,
        simAccount: SIMAccount? = null,
        showConfirmation: Boolean = true
    ): Boolean {
        if (showConfirmation) {
            // TODO: Hiển thị dialog xác nhận
            // Hiện tại sẽ gọi trực tiếp
        }
        
        return makeOutgoingCall(phoneNumber, callerDisplayName, simAccount)
    }
    
    /**
     * Kiểm tra có quyền gọi điện không
     */
    private fun hasCallPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.CALL_PHONE
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Kiểm tra app có phải default dialer không
     */
    private fun isDefaultDialer(): Boolean {
        return telecomManager.defaultDialerPackage == context.packageName
    }
    
    /**
     * Hiển thị thông báo cuộc gọi đi
     */
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    private fun showOutgoingCallNotification(
        phoneNumber: String,
        callerDisplayName: String?,
        simAccount: SIMAccount?
    ) {
        val displayName = callerDisplayName ?: phoneNumber
        val simName = simAccount?.displayName ?: simHelper.getDefaultSIMForCall().displayName
        
        callNotificationManager.showOutgoingCallNotification(
            callerName = displayName,
            callerNumber = phoneNumber,
            simName = simName
        )
    }
    
    /**
     * Lấy SIM phù hợp cho cuộc gọi
     */
    fun getSIMForCall(phoneNumber: String): SIMAccount {
        // Kiểm tra SIM đã lưu cho số này
        val customSIM = simHelper.getCustomSIM(phoneNumber)
        if (customSIM != null) {
            return customSIM
        }
        
        // Sử dụng SIM mặc định
        return simHelper.getDefaultSIMForCall()
    }
    
    /**
     * Kiểm tra có thể thực hiện cuộc gọi không
     */
    fun canMakeCall(): Boolean {
        return hasCallPermission() && isDefaultDialer()
    }
    
    /**
     * Lấy thông báo lỗi nếu không thể gọi
     */
    fun getCallError(): String? {
        return when {
            !hasCallPermission() -> "Không có quyền gọi điện"
            !isDefaultDialer() -> "Ứng dụng chưa được đặt làm ứng dụng gọi điện mặc định"
            else -> null
        }
    }
    
    /**
     * Lấy danh sách PhoneAccountHandle có sẵn
     */
    @RequiresPermission(Manifest.permission.READ_PHONE_STATE)
    private fun getAvailablePhoneAccountHandles(): List<PhoneAccountHandle> {
        return try {
            telecomManager.callCapablePhoneAccounts.toList()
        } catch (e: Exception) {
            Log.e(TAG, "Error getting call capable phone accounts", e)
            emptyList()
        }
    }
    
    /**
     * Lấy PhoneAccountHandle phù hợp với SIM account
     */
    @RequiresPermission(Manifest.permission.READ_PHONE_STATE)
    private fun getPhoneAccountHandleForSIM(simAccount: SIMAccount): PhoneAccountHandle? {
        val availableHandles = getAvailablePhoneAccountHandles()
        
        // Thử khớp theo subscription ID
        val matchedHandle = availableHandles.firstOrNull { handle ->
            // Kiểm tra xem handle có chứa subscription ID không
            handle.id.contains(simAccount.subscriptionId.toString()) ||
            handle.id == simAccount.subscriptionId.toString()
        }
        
        if (matchedHandle != null) {
            Log.d(TAG, "Found PhoneAccountHandle for SIM ${simAccount.subscriptionId}: ${matchedHandle.id}")
            return matchedHandle
        }
        
        // Nếu không tìm thấy, thử khớp theo slot index
        val slotMatchedHandle = availableHandles.firstOrNull { handle ->
            handle.id.contains("slot${simAccount.slotIndex}") ||
            handle.id.contains("sim${simAccount.slotIndex}")
        }
        
        if (slotMatchedHandle != null) {
            Log.d(TAG, "Found PhoneAccountHandle for slot ${simAccount.slotIndex}: ${slotMatchedHandle.id}")
            return slotMatchedHandle
        }
        
        // Nếu vẫn không tìm thấy, trả về handle đầu tiên
        if (availableHandles.isNotEmpty()) {
            Log.d(TAG, "Using first available PhoneAccountHandle: ${availableHandles.first().id}")
            return availableHandles.first()
        }
        
        Log.w(TAG, "No PhoneAccountHandle found for SIM ${simAccount.subscriptionId}")
        return null
    }
    
    /**
     * Debug: In ra thông tin tất cả PhoneAccountHandle có sẵn
     */
    @RequiresPermission(Manifest.permission.READ_PHONE_STATE)
    fun debugPhoneAccountHandles() {
        val handles = getAvailablePhoneAccountHandles()
        Log.d(TAG, "Available PhoneAccountHandles:")
        handles.forEachIndexed { index, handle ->
            Log.d(TAG, "Handle $index: ID=${handle.id}, Component=${handle.componentName}")
        }
    }
    
    /**
     * Test: Kiểm tra khớp SIM với PhoneAccountHandle
     */
    @RequiresPermission(Manifest.permission.READ_PHONE_STATE)
    fun testSIMToPhoneAccountMapping(simAccount: SIMAccount): Boolean {
        Log.d(TAG, "Testing SIM mapping for: ${simAccount.displayName} (ID: ${simAccount.subscriptionId}, Slot: ${simAccount.slotIndex})")
        
        debugPhoneAccountHandles()
        
        val matchedHandle = getPhoneAccountHandleForSIM(simAccount)
        if (matchedHandle != null) {
            Log.d(TAG, "✅ Successfully matched SIM ${simAccount.subscriptionId} with PhoneAccountHandle: ${matchedHandle.id}")
            return true
        } else {
            Log.w(TAG, "❌ Failed to match SIM ${simAccount.subscriptionId} with any PhoneAccountHandle")
            return false
        }
    }
    
    companion object {
        private const val TAG = "CallOutgoingManager"
    }
}
