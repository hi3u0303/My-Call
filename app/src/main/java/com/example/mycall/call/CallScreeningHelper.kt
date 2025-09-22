package com.example.mycall.call

import android.content.Context
import android.content.SharedPreferences
import android.util.Log

/**
 * Helper class để quản lý call screening (lọc cuộc gọi)
 */
class CallScreeningHelper(private val context: Context) {
    
    private val prefs: SharedPreferences = context.getSharedPreferences("call_screening", Context.MODE_PRIVATE)
    private val BLOCKED_NUMBERS_KEY = "blocked_numbers"
    private val SPAM_NUMBERS_KEY = "spam_numbers"
    
    companion object {
        private const val TAG = "CallScreeningHelper"
    }
    
    /**
     * Kiểm tra số có bị chặn không
     */
    fun isBlockedNumber(phoneNumber: String): Boolean {
        val blockedNumbers = getBlockedNumbers()
        val normalizedNumber = normalizePhoneNumber(phoneNumber)
        
        val isBlocked = blockedNumbers.any { blockedNumber ->
            normalizedNumber.contains(blockedNumber) || blockedNumber.contains(normalizedNumber)
        }
        
        Log.d(TAG, "Checking if $phoneNumber is blocked: $isBlocked")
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
            isInternational = isInternationalNumber(phoneNumber)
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
        val isInternational: Boolean
    )
}