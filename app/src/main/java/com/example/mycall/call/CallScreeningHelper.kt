package com.example.mycall.call

import android.content.Context
import android.content.SharedPreferences
import android.util.Log

/**
 * CallScreeningHelper để quản lý danh sách số bị chặn và spam
 */
class CallScreeningHelper(private val context: Context) {
    
    private val sharedPreferences: SharedPreferences = 
        context.getSharedPreferences("CallScreeningPrefs", Context.MODE_PRIVATE)
    
    private val KEY_BLOCKED_NUMBERS = "blocked_numbers"
    private val KEY_SPAM_NUMBERS = "spam_numbers"
    
    /**
     * Kiểm tra số có bị chặn không
     */
    fun isBlockedNumber(phoneNumber: String): Boolean {
        val blockedNumbers = getBlockedNumbers()
        val normalizedNumber = normalizePhoneNumber(phoneNumber)
        
        val isBlocked = blockedNumbers.any { blockedNumber ->
            normalizedNumber.contains(blockedNumber) || blockedNumber.contains(normalizedNumber)
        }
        
        if (isBlocked) {
            Log.d(TAG, "Number $phoneNumber is blocked")
        }
        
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
        
        if (isSpam) {
            Log.d(TAG, "Number $phoneNumber is marked as spam")
        }
        
        return isSpam
    }
    
    /**
     * Thêm số vào danh sách chặn
     */
    fun addBlockedNumber(phoneNumber: String) {
        val blockedNumbers = getBlockedNumbers().toMutableSet()
        blockedNumbers.add(normalizePhoneNumber(phoneNumber))
        
        sharedPreferences.edit()
            .putStringSet(KEY_BLOCKED_NUMBERS, blockedNumbers)
            .apply()
        
        Log.d(TAG, "Added $phoneNumber to blocked list")
    }
    
    /**
     * Xóa số khỏi danh sách chặn
     */
    fun removeBlockedNumber(phoneNumber: String) {
        val blockedNumbers = getBlockedNumbers().toMutableSet()
        blockedNumbers.remove(normalizePhoneNumber(phoneNumber))
        
        sharedPreferences.edit()
            .putStringSet(KEY_BLOCKED_NUMBERS, blockedNumbers)
            .apply()
        
        Log.d(TAG, "Removed $phoneNumber from blocked list")
    }
    
    /**
     * Thêm số vào danh sách spam
     */
    fun addSpamNumber(phoneNumber: String) {
        val spamNumbers = getSpamNumbers().toMutableSet()
        spamNumbers.add(normalizePhoneNumber(phoneNumber))
        
        sharedPreferences.edit()
            .putStringSet(KEY_SPAM_NUMBERS, spamNumbers)
            .apply()
        
        Log.d(TAG, "Added $phoneNumber to spam list")
    }
    
    /**
     * Xóa số khỏi danh sách spam
     */
    fun removeSpamNumber(phoneNumber: String) {
        val spamNumbers = getSpamNumbers().toMutableSet()
        spamNumbers.remove(normalizePhoneNumber(phoneNumber))
        
        sharedPreferences.edit()
            .putStringSet(KEY_SPAM_NUMBERS, spamNumbers)
            .apply()
        
        Log.d(TAG, "Removed $phoneNumber from spam list")
    }
    
    /**
     * Lấy danh sách số bị chặn
     */
    fun getBlockedNumbers(): Set<String> {
        return sharedPreferences.getStringSet(KEY_BLOCKED_NUMBERS, emptySet()) ?: emptySet()
    }
    
    /**
     * Lấy danh sách số spam
     */
    fun getSpamNumbers(): Set<String> {
        return sharedPreferences.getStringSet(KEY_SPAM_NUMBERS, emptySet()) ?: emptySet()
    }
    
    /**
     * Chuẩn hóa số điện thoại để so sánh
     */
    private fun normalizePhoneNumber(phoneNumber: String): String {
        return phoneNumber.replace(Regex("[^0-9+]"), "")
    }
    
    /**
     * Kiểm tra số có phải số điện thoại hợp lệ không
     */
    fun isValidPhoneNumber(phoneNumber: String): Boolean {
        val normalized = normalizePhoneNumber(phoneNumber)
        return normalized.length >= 7 && normalized.length <= 15
    }
    
    /**
     * Lấy thông tin về số điện thoại
     */
    fun getNumberInfo(phoneNumber: String): NumberInfo {
        return NumberInfo(
            number = phoneNumber,
            isBlocked = isBlockedNumber(phoneNumber),
            isSpam = isSpamNumber(phoneNumber),
            isValid = isValidPhoneNumber(phoneNumber)
        )
    }
    
    /**
     * Data class chứa thông tin về số điện thoại
     */
    data class NumberInfo(
        val number: String,
        val isBlocked: Boolean,
        val isSpam: Boolean,
        val isValid: Boolean
    )
    
    companion object {
        private const val TAG = "CallScreeningHelper"
    }
}