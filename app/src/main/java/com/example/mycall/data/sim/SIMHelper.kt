package com.example.mycall.data.sim

import android.content.Context
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.example.mycall.data.sim.SIMAccount
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log

/**
 * Helper class để quản lý SIM và lưu trữ cấu hình SIM cho từng số
 */
class SIMHelper(private val context: Context) {
    
    private val subscriptionManager = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as SubscriptionManager
    private val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
    private val sharedPrefs = context.getSharedPreferences("sim_config", Context.MODE_PRIVATE)
    
    companion object {
        private const val TAG = "SIMHelper"
    }
    
    /**
     * Lấy danh sách SIM có sẵn
     */
    fun getAvailableSIMCards(): List<SIMAccount> {
        val simList = mutableListOf<SIMAccount>()
        
        try {
            val subscriptionInfoList = subscriptionManager.activeSubscriptionInfoList
            subscriptionInfoList?.forEach { info ->
                simList.add(SIMAccount.fromSubscriptionInfo(info))
            }
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
        
        // Nếu không có SIM nào, thêm default SIM
        if (simList.isEmpty()) {
            simList.add(SIMAccount.getDefaultSIM())
        }
        
        return simList
    }
    
    /**
     * Kiểm tra có Dual SIM không
     */
    fun isDualSIM(): Boolean {
        return getAvailableSIMCards().size > 1
    }
    
    /**
     * Lấy SIM đã lưu cho số điện thoại
     */
    fun getCustomSIM(phoneNumber: String): SIMAccount? {
        val savedSimId = sharedPrefs.getInt("sim_$phoneNumber", -1)
        if (savedSimId == -1) return null
        
        return getAvailableSIMCards().find { it.subscriptionId == savedSimId }
    }
    
    /**
     * Lưu SIM cho số điện thoại
     */
    fun saveCustomSIM(phoneNumber: String, simAccount: SIMAccount) {
        sharedPrefs.edit()
            .putInt("sim_$phoneNumber", simAccount.subscriptionId)
            .apply()
    }
    
    /**
     * Lấy SIM mặc định cho cuộc gọi
     */
    fun getDefaultSIMForCall(): SIMAccount {
        val defaultSimId = sharedPrefs.getInt("default_sim", -1)
        if (defaultSimId != -1) {
            val sim = getAvailableSIMCards().find { it.subscriptionId == defaultSimId }
            if (sim != null) return sim
        }
        
        return getAvailableSIMCards().firstOrNull() ?: SIMAccount.getDefaultSIM()
    }
    
    /**
     * Đặt SIM mặc định
     */
    fun setDefaultSIM(simAccount: SIMAccount) {
        sharedPrefs.edit()
            .putInt("default_sim", simAccount.subscriptionId)
            .apply()
    }
    
    /**
     * Xóa cấu hình SIM cho số điện thoại
     */
    fun removeCustomSIM(phoneNumber: String) {
        sharedPrefs.edit()
            .remove("sim_$phoneNumber")
            .apply()
    }
    
    /**
     * Lấy tất cả số đã có cấu hình SIM
     */
    fun getAllConfiguredNumbers(): List<String> {
        val allKeys = sharedPrefs.all.keys
        return allKeys.filter { it.startsWith("sim_") }
            .map { it.removePrefix("sim_") }
    }
    
    /**
     * Lấy thông tin SIM chi tiết với quyền đầy đủ
     */
    fun getDetailedSIMInfo(): List<SIMAccount> {
        val simList = mutableListOf<SIMAccount>()
        
        try {
            // Kiểm tra quyền READ_PHONE_STATE
            if (!hasPhoneStatePermission()) {
                Log.w(TAG, "Missing READ_PHONE_STATE permission for detailed SIM info")
                return getAvailableSIMCards() // Fallback to basic info
            }
            
            val subscriptionInfoList = subscriptionManager.activeSubscriptionInfoList
            subscriptionInfoList?.forEach { info ->
                val simAccount = SIMAccount.fromSubscriptionInfo(info)
                
                // Thêm thông tin chi tiết nếu có quyền
                val detailedAccount = simAccount.copy(
                    phoneNumber = getSIMPhoneNumber(info.subscriptionId),
                    carrierName = getCarrierName(info.subscriptionId)
                )
                
                simList.add(detailedAccount)
                Log.d(TAG, "Added SIM: ${detailedAccount.displayName} (${detailedAccount.phoneNumber})")
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Security exception getting detailed SIM info", e)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting detailed SIM info", e)
        }
        
        // Nếu không có SIM nào, thêm default SIM
        if (simList.isEmpty()) {
            simList.add(SIMAccount.getDefaultSIM())
        }
        
        return simList
    }
    
    /**
     * Kiểm tra quyền READ_PHONE_STATE
     */
    private fun hasPhoneStatePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context, 
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Lấy số điện thoại của SIM
     */
    private fun getSIMPhoneNumber(subscriptionId: Int): String? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                val subscriptionInfo = subscriptionManager.getActiveSubscriptionInfo(subscriptionId)
                subscriptionInfo?.number
            } else {
                telephonyManager.line1Number
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting SIM phone number", e)
            null
        }
    }
    
    /**
     * Lấy tên nhà mạng của SIM
     */
    private fun getCarrierName(subscriptionId: Int): String {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                val subscriptionInfo = subscriptionManager.getActiveSubscriptionInfo(subscriptionId)
                subscriptionInfo?.carrierName?.toString() ?: "Unknown Carrier"
            } else {
                telephonyManager.networkOperatorName ?: "Unknown Carrier"
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting carrier name", e)
            "Unknown Carrier"
        }
    }
    
    /**
     * Lấy thông tin SIM cho block callers
     */
    fun getSIMInfoForBlocking(): SIMBlockingInfo {
        val availableSIMs = getDetailedSIMInfo()
        val isDualSIM = isDualSIM()
        val currentCarrier = getCurrentCarrierName()
        
        return SIMBlockingInfo(
            availableSIMs = availableSIMs,
            isDualSIM = isDualSIM,
            currentCarrier = currentCarrier,
            hasPhoneStatePermission = hasPhoneStatePermission()
        )
    }
    
    /**
     * Lấy tên nhà mạng hiện tại
     */
    private fun getCurrentCarrierName(): String {
        return try {
            telephonyManager.networkOperatorName ?: "Unknown Carrier"
        } catch (e: Exception) {
            Log.e(TAG, "Error getting current carrier name", e)
            "Unknown Carrier"
        }
    }
    
    /**
     * Data class chứa thông tin SIM cho block callers
     */
    data class SIMBlockingInfo(
        val availableSIMs: List<SIMAccount>,
        val isDualSIM: Boolean,
        val currentCarrier: String,
        val hasPhoneStatePermission: Boolean
    )
}
