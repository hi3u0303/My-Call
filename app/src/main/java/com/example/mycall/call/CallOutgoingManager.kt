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
    private val callScreeningHelper = CallScreeningHelper(context)
    
    /**
     * Thực hiện cuộc gọi đi
     */
    fun makeOutgoingCall(
        phoneNumber: String,
        callerDisplayName: String? = null,
        simAccount: SIMAccount? = null
    ): Boolean {
        Log.d(TAG, "makeOutgoingCall called with:")
        Log.d(TAG, "  phoneNumber: $phoneNumber")
        Log.d(TAG, "  callerDisplayName: $callerDisplayName")
        Log.d(TAG, "  simAccount: ${simAccount?.displayName}")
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
            
            // Kiểm tra xem có phải USSD code không (ví dụ: *101#, *100#)
            val isUssdCode = isUssdCode(phoneNumber)
            
            // Chỉ kiểm tra số bị chặn nếu KHÔNG phải USSD code
            // USSD code (gọi nhà mạng) luôn được phép
            if (!isUssdCode && isNumberBlocked(phoneNumber)) {
                Log.w(TAG, "Cannot make call to blocked number: $phoneNumber")
                showBlockedCallNotification(phoneNumber, callerDisplayName)
                return false
            }
            
            // Chuẩn bị URI - encode USSD code nếu cần
            val encodedNumber = if (isUssdCode) {
                encodeUssdCode(phoneNumber)
            } else {
                phoneNumber
            }
            
            Log.d(TAG, "Original number: $phoneNumber")
            Log.d(TAG, "Encoded number: $encodedNumber")
            Log.d(TAG, "Is USSD code: $isUssdCode")
            
            val uri = Uri.parse("tel:$encodedNumber")
            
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
                    putString("caller_display_name", callerDisplayName)
                    Log.d(TAG, "Saved caller display name: $callerDisplayName")
                }
            }
            
            
            // Thực hiện cuộc gọi
            telecomManager.placeCall(uri, extras)
            
            // Lưu SIM đã sử dụng (chỉ cho số điện thoại thông thường, không lưu cho USSD)
            if (!isUssdCode && simAccount != null) {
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
    fun canMakeCall(phoneNumber: String? = null): Boolean {
        val hasPermission = hasCallPermission() && isDefaultDialer()
        if (!hasPermission) return false
        
        // Kiểm tra số bị chặn nếu có số điện thoại
        if (phoneNumber != null && isNumberBlocked(phoneNumber)) {
            return false
        }
        
        return true
    }
    
    /**
     * Kiểm tra số có bị chặn không
     */
    private fun isNumberBlocked(phoneNumber: String): Boolean {
        val numberInfo = callScreeningHelper.getNumberInfo(phoneNumber)
        
        // Luôn cho phép số khẩn cấp
        if (numberInfo.isEmergency) {
            Log.d(TAG, "Emergency number allowed: $phoneNumber")
            return false
        }
        
        // Kiểm tra số bị chặn
        val isBlocked = numberInfo.isBlocked
        Log.d(TAG, "Checking if $phoneNumber is blocked: $isBlocked")
        return isBlocked
    }
    
    /**
     * Hiển thị thông báo khi cuộc gọi bị chặn
     */
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    private fun showBlockedCallNotification(
        phoneNumber: String,
        callerDisplayName: String?
    ) {
        val displayName = callerDisplayName ?: phoneNumber
        val blockingMethod = callScreeningHelper.getBlockingMethod()
        
        val message = when (blockingMethod) {
            CallScreeningHelper.BLOCKING_METHOD_APP -> "Số $displayName đã bị chặn trong ứng dụng"
            CallScreeningHelper.BLOCKING_METHOD_SYSTEM -> "Số $displayName đã bị chặn trong hệ thống Android"
            CallScreeningHelper.BLOCKING_METHOD_CARRIER -> "Số $displayName đã bị chặn từ nhà mạng"
            else -> "Số $displayName đã bị chặn"
        }
        
        Log.d(TAG, "Blocked call: $phoneNumber - $message")
    }
    
    /**
     * Lấy thông báo lỗi nếu không thể gọi
     */
    fun getCallError(phoneNumber: String? = null): String? {
        return when {
            !hasCallPermission() -> "Không có quyền gọi điện"
            !isDefaultDialer() -> "Ứng dụng chưa được đặt làm ứng dụng gọi điện mặc định"
            phoneNumber != null && isNumberBlocked(phoneNumber) -> "Số $phoneNumber đã bị chặn"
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
    
    /**
     * Kiểm tra số có bị chặn không với thông tin SIM
     */
    private fun isNumberBlockedWithSIM(phoneNumber: String, simAccount: SIMAccount?): Boolean {
        val numberInfo = callScreeningHelper.getNumberInfoWithSIM(phoneNumber, simAccount)
        
        // Luôn cho phép số khẩn cấp
        if (numberInfo.isEmergency) {
            Log.d(TAG, "Emergency number allowed: $phoneNumber")
            return false
        }
        
        // Kiểm tra số bị chặn
        val isBlocked = numberInfo.isBlocked
        Log.d(TAG, "Checking if $phoneNumber is blocked with SIM ${simAccount?.displayName}: $isBlocked")
        return isBlocked
    }
    
    /**
     * Thực hiện cuộc gọi đi với kiểm tra SIM
     */
    fun makeOutgoingCallWithSIMCheck(
        phoneNumber: String,
        callerDisplayName: String? = null,
        simAccount: SIMAccount? = null
    ): Boolean {
        return try {
            Log.d(TAG, "Making outgoing call to: $phoneNumber with SIM: ${simAccount?.displayName}")
            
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
            
            // Kiểm tra số bị chặn với thông tin SIM
            if (isNumberBlockedWithSIM(phoneNumber, simAccount)) {
                Log.w(TAG, "Cannot make call to blocked number: $phoneNumber")
                showBlockedCallNotificationWithSIM(phoneNumber, callerDisplayName, simAccount)
                return false
            }
            
            // Thực hiện cuộc gọi với SIM
            return makeOutgoingCall(phoneNumber, callerDisplayName, simAccount)
            
        } catch (e: Exception) {
            Log.e(TAG, "Error making outgoing call with SIM check", e)
            false
        }
    }
    
    /**
     * Hiển thị thông báo khi cuộc gọi bị chặn với thông tin SIM
     */
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    private fun showBlockedCallNotificationWithSIM(
        phoneNumber: String,
        callerDisplayName: String?,
        simAccount: SIMAccount?
    ) {
        val displayName = callerDisplayName ?: phoneNumber
        val simName = simAccount?.displayName ?: "Default SIM"
        val blockingMethod = callScreeningHelper.getBlockingMethod()
        
        val message = when (blockingMethod) {
            CallScreeningHelper.BLOCKING_METHOD_APP -> "Số $displayName đã bị chặn trong ứng dụng (SIM: $simName)"
            CallScreeningHelper.BLOCKING_METHOD_SYSTEM -> "Số $displayName đã bị chặn trong hệ thống Android (SIM: $simName)"
            CallScreeningHelper.BLOCKING_METHOD_CARRIER -> "Số $displayName đã bị chặn từ nhà mạng (SIM: $simName)"
            else -> "Số $displayName đã bị chặn (SIM: $simName)"
        }
        
        Log.d(TAG, "Blocked call: $phoneNumber with SIM: $simName - $message")
    }
    
    /**
     * Kiểm tra xem số điện thoại có phải USSD code không
     * USSD code thường bắt đầu bằng * và kết thúc bằng #
     * Ví dụ: *101# (kiểm tra số dư), *100# (đăng ký gói cước), *102# (kiểm tra sim), v.v.
     */
    private fun isUssdCode(phoneNumber: String): Boolean {
        val trimmed = phoneNumber.trim()
        
        // USSD code thường có format: *<số>#
        // Ví dụ: *101#, *100#, *102#, *110*<số>#
        val ussdPattern = Regex("^\\*[0-9*#]+#$")
        
        val isUssd = ussdPattern.matches(trimmed)
        
        if (isUssd) {
            Log.d(TAG, "Detected USSD code: $phoneNumber")
        }
        
        return isUssd
    }
    
    /**
     * Encode USSD code để hỗ trợ Android 8+ (Oreo trở đi)
     * Android 8+ hạn chế gọi USSD trực tiếp vì lý do bảo mật
     * Cần encode ký tự đặc biệt:
     * - * -> %2A
     * - # -> %23
     */
    private fun encodeUssdCode(ussdCode: String): String {
        // Encode ký tự đặc biệt trong USSD code
        val encoded = ussdCode
            .replace("*", "%2A")  // Encode *
            .replace("#", "%23")  // Encode #
        
        Log.d(TAG, "Encoded USSD code: $ussdCode -> $encoded")
        return encoded
    }
    
    /**
     * Lấy danh sách USSD code phổ biến của các nhà mạng Việt Nam
     * Đây là các mã thường dùng để kiểm tra số dư, đăng ký gói cước, v.v.
     */
    fun getCommonUssdCodes(): List<UssdCodeInfo> {
        return listOf(
            // Viettel
            UssdCodeInfo("*101#", "Kiểm tra số dư tài khoản chính", "Viettel"),
            UssdCodeInfo("*102#", "Kiểm tra thông tin thuê bao", "Viettel"),
            UssdCodeInfo("*100#", "Quản lý dịch vụ 3G/4G", "Viettel"),
            UssdCodeInfo("*098#", "Nạp thẻ cào", "Viettel"),
            
            // Vinaphone
            UssdCodeInfo("*101#", "Kiểm tra số dư", "Vinaphone"),
            UssdCodeInfo("*100#", "Quản lý dịch vụ", "Vinaphone"),
            UssdCodeInfo("*102#", "Kiểm tra thông tin thuê bao", "Vinaphone"),
            
            // Mobifone
            UssdCodeInfo("*101#", "Kiểm tra số dư", "Mobifone"),
            UssdCodeInfo("*100#", "Quản lý dịch vụ", "Mobifone"),
            UssdCodeInfo("*999#", "Tra cứu thông tin", "Mobifone"),
            
            // Vietnamobile
            UssdCodeInfo("*101#", "Kiểm tra số dư", "Vietnamobile"),
            UssdCodeInfo("*100#", "Quản lý dịch vụ", "Vietnamobile")
        )
    }
    
    /**
     * Data class chứa thông tin USSD code
     */
    data class UssdCodeInfo(
        val code: String,
        val description: String,
        val carrier: String
    )
    
    companion object {
        private const val TAG = "CallOutgoingManager"
    }
}
