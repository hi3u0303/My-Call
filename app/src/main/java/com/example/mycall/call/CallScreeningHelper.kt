package com.example.mycall.call

import android.content.Context
import android.content.SharedPreferences
import android.provider.BlockedNumberContract
import android.util.Log
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import android.Manifest
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.telephony.SubscriptionInfo
import com.example.mycall.data.sim.SIMAccount
import com.example.mycall.data.sim.SIMHelper

/**
 * Helper class để quản lý call screening (lọc cuộc gọi)
 * Hỗ trợ 3 phương pháp chặn cuộc gọi:
 * 1. Ứng dụng: Kiểm tra số, tự reject call
 * 2. Android hệ thống: Dùng BlockedNumberContract
 * 3. Nhà mạng: Chặn trực tiếp từ phía trạm
 */
class CallScreeningHelper(private val context: Context) {
    
    private val prefs: SharedPreferences = context.getSharedPreferences("call_screening", Context.MODE_PRIVATE)
    private val BLOCKED_NUMBERS_KEY = "blocked_numbers"
    private val SPAM_NUMBERS_KEY = "spam_numbers"
    private val BLOCKING_METHOD_KEY = "blocking_method"
    private val CARRIER_BLOCKING_KEY = "carrier_blocking_numbers"
    
    private val carrierBlockingService = CarrierBlockingService(context)
    private val subscriptionManager = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as SubscriptionManager
    private val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
    
    companion object {
        private const val TAG = "CallScreeningHelper"
        
        // Các phương pháp chặn cuộc gọi
        const val BLOCKING_METHOD_APP = "app" // Ứng dụng tự reject
        const val BLOCKING_METHOD_SYSTEM = "system" // Android hệ thống
        const val BLOCKING_METHOD_CARRIER = "carrier" // Nhà mạng
    }
    
    /**
     * Kiểm tra số có bị chặn không (tất cả phương pháp)
     * TỪ CHỐI TẤT CẢ cuộc gọi trong danh sách block callers
     * USSD codes (gọi nhà mạng) luôn được phép
     */
    fun isBlockedNumber(phoneNumber: String): Boolean {
        val normalizedNumber = normalizePhoneNumber(phoneNumber)
        
        Log.d(TAG, "🔍 CHECKING IF NUMBER IS BLOCKED: $phoneNumber")
        
        // USSD codes (gọi nhà mạng) luôn được phép - KHÔNG bao giờ chặn
        if (isUssdCode(phoneNumber)) {
            Log.d(TAG, "✅ USSD code detected - ALWAYS ALLOW: $phoneNumber")
            return false
        }
        
        // Kiểm tra tất cả phương pháp chặn
        val isAppBlocked = isBlockedInApp(phoneNumber)
        val isSystemBlocked = isBlockedInSystem(phoneNumber)
        val isCarrierBlocked = isBlockedInCarrier(phoneNumber)
        
        val isBlocked = isAppBlocked || isSystemBlocked || isCarrierBlocked
        
        Log.d(TAG, "Blocking check results:")
        Log.d(TAG, "  - App blocked: $isAppBlocked")
        Log.d(TAG, "  - System blocked: $isSystemBlocked")
        Log.d(TAG, "  - Carrier blocked: $isCarrierBlocked")
        Log.d(TAG, "  - Final result: $isBlocked")
        
        return isBlocked
    }
    
    /**
     * Kiểm tra số bị chặn trong ứng dụng
     */
    private fun isBlockedInApp(phoneNumber: String): Boolean {
        val blockedNumbers = getBlockedNumbers()
        val normalizedNumber = normalizePhoneNumber(phoneNumber)
        
        Log.d(TAG, "🔍 App blocking check:")
        Log.d(TAG, "  - Phone: $phoneNumber")
        Log.d(TAG, "  - Normalized: $normalizedNumber")
        Log.d(TAG, "  - Blocked numbers count: ${blockedNumbers.size}")
        Log.d(TAG, "  - Blocked numbers: $blockedNumbers")
        
        val isBlocked = blockedNumbers.any { blockedNumber ->
            val contains = normalizedNumber.contains(blockedNumber) || blockedNumber.contains(normalizedNumber)
            if (contains) {
                Log.d(TAG, "  - Match found: $blockedNumber")
            }
            contains
        }
        
        Log.d(TAG, "  - Result: $isBlocked")
        return isBlocked
    }
    
    /**
     * Kiểm tra số bị chặn trong hệ thống Android (BlockedNumberContract)
     */
    @RequiresApi(Build.VERSION_CODES.N)
    private fun isBlockedInSystem(phoneNumber: String): Boolean {
        return try {
            val result = BlockedNumberContract.isBlocked(context, phoneNumber)
            Log.d(TAG, "System blocking check for $phoneNumber: $result")
            result
        } catch (e: Exception) {
            Log.e(TAG, "Error checking system blocking: ${e.message}")
            false
        }
    }
    
    /**
     * Kiểm tra số bị chặn từ nhà mạng
     */
    private fun isBlockedInCarrier(phoneNumber: String): Boolean {
        // Sử dụng CarrierBlockingService để kiểm tra
        val isBlocked = carrierBlockingService.isBlockedByCarrier(phoneNumber)
        
        Log.d(TAG, "Carrier blocking check for $phoneNumber: $isBlocked")
        return isBlocked
    }
    
    /**
     * Kiểm tra số có phải spam không
     */
    fun isSpamNumber(phoneNumber: String): Boolean {
        val spamNumbers = getSpamNumbers()
        val normalizedNumber = normalizePhoneNumber(phoneNumber)
        
        val isSpam = spamNumbers.any { spamNumber ->
            normalizedNumber.contains(spamNumber) || spamNumber.contains(normalizedNumber)
        }
        
        Log.d(TAG, "Checking if $phoneNumber is spam: $isSpam")
        return isSpam
    }
    
    /**
     * Thêm số vào danh sách chặn
     */
    fun addBlockedNumber(phoneNumber: String) {
        val blockedNumbers = getBlockedNumbers().toMutableSet()
        blockedNumbers.add(normalizePhoneNumber(phoneNumber))
        
        prefs.edit()
            .putStringSet(BLOCKED_NUMBERS_KEY, blockedNumbers)
            .apply()
        
        Log.d(TAG, "Added $phoneNumber to blocked list")
    }
    
    /**
     * Xóa số khỏi danh sách chặn
     */
    fun removeBlockedNumber(phoneNumber: String) {
        val blockedNumbers = getBlockedNumbers().toMutableSet()
        blockedNumbers.remove(normalizePhoneNumber(phoneNumber))
        
        prefs.edit()
            .putStringSet(BLOCKED_NUMBERS_KEY, blockedNumbers)
            .apply()
        
        Log.d(TAG, "Removed $phoneNumber from blocked list")
    }
    
    /**
     * Thêm số vào danh sách spam
     */
    fun addSpamNumber(phoneNumber: String) {
        val spamNumbers = getSpamNumbers().toMutableSet()
        spamNumbers.add(normalizePhoneNumber(phoneNumber))
        
        prefs.edit()
            .putStringSet(SPAM_NUMBERS_KEY, spamNumbers)
            .apply()
        
        Log.d(TAG, "Added $phoneNumber to spam list")
    }
    
    /**
     * Xóa số khỏi danh sách spam
     */
    fun removeSpamNumber(phoneNumber: String) {
        val spamNumbers = getSpamNumbers().toMutableSet()
        spamNumbers.remove(normalizePhoneNumber(phoneNumber))
        
        prefs.edit()
            .putStringSet(SPAM_NUMBERS_KEY, spamNumbers)
            .apply()
        
        Log.d(TAG, "Removed $phoneNumber from spam list")
    }
    
    /**
     * Lấy danh sách số bị chặn
     */
    fun getBlockedNumbers(): Set<String> {
        return prefs.getStringSet(BLOCKED_NUMBERS_KEY, emptySet()) ?: emptySet()
    }
    
    /**
     * Lấy danh sách số spam
     */
    fun getSpamNumbers(): Set<String> {
        return prefs.getStringSet(SPAM_NUMBERS_KEY, emptySet()) ?: emptySet()
    }
    
    /**
     * Chuẩn hóa số điện thoại để so sánh
     */
    private fun normalizePhoneNumber(phoneNumber: String): String {
        return phoneNumber.replace(Regex("[^0-9+]"), "")
    }
    
    /**
     * Kiểm tra số có phải số khẩn cấp không
     */
    fun isEmergencyNumber(phoneNumber: String): Boolean {
        val emergencyNumbers = listOf("112", "113", "114", "115", "911", "999")
        val normalizedNumber = normalizePhoneNumber(phoneNumber)
        
        return emergencyNumbers.any { emergency ->
            normalizedNumber.contains(emergency) || emergency.contains(normalizedNumber)
        }
    }
    
    /**
     * Kiểm tra số có phải số quốc tế không
     */
    fun isInternationalNumber(phoneNumber: String): Boolean {
        val normalizedNumber = normalizePhoneNumber(phoneNumber)
        return normalizedNumber.startsWith("+") || normalizedNumber.startsWith("00")
    }
    
    /**
     * Kiểm tra xem số điện thoại có phải USSD code không
     * USSD code thường bắt đầu bằng * và kết thúc bằng #
     * Ví dụ: *101# (kiểm tra số dư), *100# (đăng ký gói cước), *102# (kiểm tra sim), v.v.
     */
    fun isUssdCode(phoneNumber: String): Boolean {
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
     * Lấy thông tin chi tiết về số điện thoại
     */
    fun getNumberInfo(phoneNumber: String): NumberInfo {
        val normalizedNumber = normalizePhoneNumber(phoneNumber)
        
        return NumberInfo(
            originalNumber = phoneNumber,
            normalizedNumber = normalizedNumber,
            isBlocked = isBlockedNumber(phoneNumber),
            isSpam = isSpamNumber(phoneNumber),
            isEmergency = isEmergencyNumber(phoneNumber),
            isInternational = isInternationalNumber(phoneNumber),
            isUssdCode = isUssdCode(phoneNumber)
        )
    }
    
    // ========== QUẢN LÝ PHƯƠNG PHÁP CHẶN ==========
    
    /**
     * Thiết lập phương pháp chặn cuộc gọi
     */
    fun setBlockingMethod(method: String) {
        prefs.edit()
            .putString(BLOCKING_METHOD_KEY, method)
            .apply()
        Log.d(TAG, "Blocking method set to: $method")
    }
    
    /**
     * Lấy phương pháp chặn hiện tại
     */
    fun getBlockingMethod(): String {
        return prefs.getString(BLOCKING_METHOD_KEY, BLOCKING_METHOD_APP) ?: BLOCKING_METHOD_APP
    }
    
    // ========== QUẢN LÝ SỐ BỊ CHẶN TRONG HỆ THỐNG ANDROID ==========
    
    /**
     * Thêm số vào danh sách chặn của hệ thống Android
     */
    @RequiresApi(Build.VERSION_CODES.N)
    fun addBlockedNumberToSystem(phoneNumber: String): Boolean {
        return try {
            val values = android.content.ContentValues().apply {
                put(BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER, phoneNumber)
            }
            val uri = context.contentResolver.insert(BlockedNumberContract.BlockedNumbers.CONTENT_URI, values)
            val success = uri != null
            Log.d(TAG, "Added $phoneNumber to system blocking: $success")
            success
        } catch (e: Exception) {
            Log.e(TAG, "Error adding number to system blocking: ${e.message}")
            false
        }
    }
    
    /**
     * Xóa số khỏi danh sách chặn của hệ thống Android
     */
    @RequiresApi(Build.VERSION_CODES.N)
    fun removeBlockedNumberFromSystem(phoneNumber: String): Boolean {
        return try {
            val where = "${BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER} = ?"
            val whereArgs = arrayOf(phoneNumber)
            val deletedRows = context.contentResolver.delete(
                BlockedNumberContract.BlockedNumbers.CONTENT_URI,
                where,
                whereArgs
            )
            val success = deletedRows > 0
            Log.d(TAG, "Removed $phoneNumber from system blocking: $success")
            success
        } catch (e: Exception) {
            Log.e(TAG, "Error removing number from system blocking: ${e.message}")
            false
        }
    }
    
    /**
     * Lấy danh sách số bị chặn từ hệ thống Android
     */
    @RequiresApi(Build.VERSION_CODES.N)
    fun getSystemBlockedNumbers(): List<String> {
        return try {
            val cursor = context.contentResolver.query(
                BlockedNumberContract.BlockedNumbers.CONTENT_URI,
                arrayOf(BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER),
                null,
                null,
                null
            )
            
            val numbers = mutableListOf<String>()
            cursor?.use {
                while (it.moveToNext()) {
                    val number = it.getString(0)
                    numbers.add(number)
                }
            }
            Log.d(TAG, "Retrieved ${numbers.size} system blocked numbers")
            numbers
        } catch (e: Exception) {
            Log.e(TAG, "Error getting system blocked numbers: ${e.message}")
            emptyList()
        }
    }
    
    // ========== QUẢN LÝ SỐ BỊ CHẶN TỪ NHÀ MẠNG ==========
    
    /**
     * Thêm số vào danh sách chặn từ nhà mạng
     */
    fun addCarrierBlockedNumber(phoneNumber: String) {
        val success = carrierBlockingService.addBlockedNumber(phoneNumber)
        if (success) {
            Log.d(TAG, "Added $phoneNumber to carrier blocking list")
        } else {
            Log.e(TAG, "Failed to add $phoneNumber to carrier blocking list")
        }
    }
    
    /**
     * Xóa số khỏi danh sách chặn từ nhà mạng
     */
    fun removeCarrierBlockedNumber(phoneNumber: String) {
        val success = carrierBlockingService.removeBlockedNumber(phoneNumber)
        if (success) {
            Log.d(TAG, "Removed $phoneNumber from carrier blocking list")
        } else {
            Log.e(TAG, "Failed to remove $phoneNumber from carrier blocking list")
        }
    }
    
    /**
     * Lấy danh sách số bị chặn từ nhà mạng
     */
    fun getCarrierBlockedNumbers(): Set<String> {
        return carrierBlockingService.getCarrierBlockedNumbers().toSet()
    }
    
    // ========== QUẢN LÝ TỔNG HỢP ==========
    
    /**
     * Thêm số vào tất cả phương pháp chặn
     */
    fun addBlockedNumberToAllMethods(phoneNumber: String): Boolean {
        val normalizedNumber = normalizePhoneNumber(phoneNumber)
        var allSuccess = true
        
        // Thêm vào app blocking
        addBlockedNumber(normalizedNumber)
        
        // Thêm vào system blocking (Android 7+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val systemSuccess = addBlockedNumberToSystem(normalizedNumber)
            allSuccess = allSuccess && systemSuccess
        }
        
        // Thêm vào carrier blocking
        addCarrierBlockedNumber(normalizedNumber)
        
        Log.d(TAG, "Added $phoneNumber to all blocking methods: $allSuccess")
        return allSuccess
    }
    
    /**
     * Xóa số khỏi tất cả phương pháp chặn
     */
    fun removeBlockedNumberFromAllMethods(phoneNumber: String): Boolean {
        val normalizedNumber = normalizePhoneNumber(phoneNumber)
        var allSuccess = true
        
        // Xóa khỏi app blocking
        removeBlockedNumber(normalizedNumber)
        
        // Xóa khỏi system blocking (Android 7+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val systemSuccess = removeBlockedNumberFromSystem(normalizedNumber)
            allSuccess = allSuccess && systemSuccess
        }
        
        // Xóa khỏi carrier blocking
        removeCarrierBlockedNumber(normalizedNumber)
        
        Log.d(TAG, "Removed $phoneNumber from all blocking methods: $allSuccess")
        return allSuccess
    }
    
    /**
     * Lấy thống kê về số bị chặn
     */
    fun getBlockingStats(): BlockingStats {
        val appBlocked = getBlockedNumbers().size
        val systemBlocked = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            getSystemBlockedNumbers().size
        } else 0
        val carrierBlocked = getCarrierBlockedNumbers().size
        
        return BlockingStats(
            appBlocked = appBlocked,
            systemBlocked = systemBlocked,
            carrierBlocked = carrierBlocked,
            currentMethod = getBlockingMethod()
        )
    }
    
    /**
     * Kiểm tra số có bị chặn không với thông tin SIM
     */
    fun isBlockedNumberWithSIM(phoneNumber: String, simAccount: SIMAccount? = null): Boolean {
        val normalizedNumber = normalizePhoneNumber(phoneNumber)
        
        Log.d(TAG, "🔍 CHECKING IF NUMBER IS BLOCKED WITH SIM INFO: $phoneNumber")
        Log.d(TAG, "SIM Account: ${simAccount?.displayName} (${simAccount?.subscriptionId})")
        
        // Kiểm tra tất cả phương pháp chặn
        val isAppBlocked = isBlockedInApp(phoneNumber)
        val isSystemBlocked = isBlockedInSystem(phoneNumber)
        val isCarrierBlocked = isBlockedInCarrier(phoneNumber)
        
        val isBlocked = isAppBlocked || isSystemBlocked || isCarrierBlocked
        
        Log.d(TAG, "Blocking check results with SIM info:")
        Log.d(TAG, "  - App blocked: $isAppBlocked")
        Log.d(TAG, "  - System blocked: $isSystemBlocked")
        Log.d(TAG, "  - Carrier blocked: $isCarrierBlocked")
        Log.d(TAG, "  - SIM Account: ${simAccount?.displayName}")
        Log.d(TAG, "  - Final result: $isBlocked")
        
        return isBlocked
    }
    
    /**
     * Lấy thông tin chi tiết về số điện thoại với SIM
     */
    fun getNumberInfoWithSIM(phoneNumber: String, simAccount: SIMAccount? = null): NumberInfoWithSIM {
        val normalizedNumber = normalizePhoneNumber(phoneNumber)
        
        return NumberInfoWithSIM(
            originalNumber = phoneNumber,
            normalizedNumber = normalizedNumber,
            isBlocked = isBlockedNumberWithSIM(phoneNumber, simAccount),
            isSpam = isSpamNumber(phoneNumber),
            isEmergency = isEmergencyNumber(phoneNumber),
            isInternational = isInternationalNumber(phoneNumber),
            isUssdCode = isUssdCode(phoneNumber),
            simAccount = simAccount,
            blockingMethod = getBlockingMethod()
        )
    }
    
    /**
     * Data class chứa thông tin về số điện thoại
     */
    data class NumberInfo(
        val originalNumber: String,
        val normalizedNumber: String,
        val isBlocked: Boolean,
        val isSpam: Boolean,
        val isEmergency: Boolean,
        val isInternational: Boolean,
        val isUssdCode: Boolean
    )
    
    /**
     * Data class chứa thống kê về chặn cuộc gọi
     */
    data class BlockingStats(
        val appBlocked: Int,
        val systemBlocked: Int,
        val carrierBlocked: Int,
        val currentMethod: String
    )

    /**
     * Data class chứa thông tin về số điện thoại với SIM
     */
    data class NumberInfoWithSIM(
        val originalNumber: String,
        val normalizedNumber: String,
        val isBlocked: Boolean,
        val isSpam: Boolean,
        val isEmergency: Boolean,
        val isInternational: Boolean,
        val isUssdCode: Boolean,
        val simAccount: SIMAccount?,
        val blockingMethod: String
    )
}