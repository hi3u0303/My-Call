package com.example.mycall.call

import android.content.Context
import android.telephony.TelephonyManager
import android.util.Log
import java.util.concurrent.ConcurrentHashMap

/**
 * Service mô phỏng việc chặn cuộc gọi từ phía nhà mạng
 * Trong thực tế, đây sẽ là API từ nhà mạng hoặc carrier-specific implementation
 */
class CarrierBlockingService(private val context: Context) {
    
    private val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
    private val blockedNumbers = ConcurrentHashMap<String, BlockingInfo>()
    
    companion object {
        private const val TAG = "CarrierBlockingService"
    }
    
    /**
     * Thêm số vào danh sách chặn từ nhà mạng
     */
    fun addBlockedNumber(phoneNumber: String, reason: String = "User blocked"): Boolean {
        return try {
            val normalizedNumber = normalizePhoneNumber(phoneNumber)
            val blockingInfo = BlockingInfo(
                phoneNumber = normalizedNumber,
                reason = reason,
                timestamp = System.currentTimeMillis(),
                carrier = getCurrentCarrier()
            )
            
            blockedNumbers[normalizedNumber] = blockingInfo
            
            // Trong thực tế, đây sẽ là API call đến nhà mạng
            simulateCarrierAPI(normalizedNumber, true)
            
            Log.d(TAG, "Added $normalizedNumber to carrier blocking")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error adding number to carrier blocking: ${e.message}")
            false
        }
    }
    
    /**
     * Xóa số khỏi danh sách chặn từ nhà mạng
     */
    fun removeBlockedNumber(phoneNumber: String): Boolean {
        return try {
            val normalizedNumber = normalizePhoneNumber(phoneNumber)
            val removed = blockedNumbers.remove(normalizedNumber) != null
            
            // Trong thực tế, đây sẽ là API call đến nhà mạng
            simulateCarrierAPI(normalizedNumber, false)
            
            Log.d(TAG, "Removed $normalizedNumber from carrier blocking: $removed")
            removed
        } catch (e: Exception) {
            Log.e(TAG, "Error removing number from carrier blocking: ${e.message}")
            false
        }
    }
    
    /**
     * Kiểm tra số có bị chặn từ nhà mạng không
     */
    fun isBlockedByCarrier(phoneNumber: String): Boolean {
        val normalizedNumber = normalizePhoneNumber(phoneNumber)
        val isBlocked = blockedNumbers.containsKey(normalizedNumber)
        
        Log.d(TAG, "Checking carrier blocking for $normalizedNumber: $isBlocked")
        return isBlocked
    }
    
    /**
     * Lấy danh sách số bị chặn từ nhà mạng
     */
    fun getCarrierBlockedNumbers(): List<String> {
        return blockedNumbers.keys.toList()
    }
    
    /**
     * Lấy thông tin chi tiết về số bị chặn
     */
    fun getBlockingInfo(phoneNumber: String): BlockingInfo? {
        val normalizedNumber = normalizePhoneNumber(phoneNumber)
        return blockedNumbers[normalizedNumber]
    }
    
    /**
     * Lấy thống kê chặn từ nhà mạng
     */
    fun getCarrierBlockingStats(): CarrierBlockingStats {
        val totalBlocked = blockedNumbers.size
        val carriers = blockedNumbers.values.map { it.carrier }.distinct()
        
        return CarrierBlockingStats(
            totalBlocked = totalBlocked,
            carriers = carriers,
            currentCarrier = getCurrentCarrier()
        )
    }
    
    /**
     * Mô phỏng API call đến nhà mạng
     */
    private fun simulateCarrierAPI(phoneNumber: String, block: Boolean) {
        // Trong thực tế, đây sẽ là HTTP request đến API của nhà mạng
        Log.d(TAG, "Simulating carrier API: ${if (block) "block" else "unblock"} $phoneNumber")
        
        // Mô phỏng delay network
        Thread.sleep(100)
        
        // Mô phỏng response từ nhà mạng
        val success = Math.random() > 0.1 // 90% success rate
        Log.d(TAG, "Carrier API response: $success")
    }
    
    /**
     * Lấy thông tin nhà mạng hiện tại
     */
    private fun getCurrentCarrier(): String {
        return try {
            val carrierName = telephonyManager.networkOperatorName
            if (carrierName.isNullOrEmpty()) {
                "Unknown Carrier"
            } else {
                carrierName
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting carrier info: ${e.message}")
            "Unknown Carrier"
        }
    }
    
    /**
     * Chuẩn hóa số điện thoại
     */
    private fun normalizePhoneNumber(phoneNumber: String): String {
        return phoneNumber.replace(Regex("[^0-9+]"), "")
    }
    
    /**
     * Data class chứa thông tin chặn từ nhà mạng
     */
    data class BlockingInfo(
        val phoneNumber: String,
        val reason: String,
        val timestamp: Long,
        val carrier: String
    )
    
    /**
     * Data class chứa thống kê chặn từ nhà mạng
     */
    data class CarrierBlockingStats(
        val totalBlocked: Int,
        val carriers: List<String>,
        val currentCarrier: String
    )
}
