package com.example.mycall.data.sim

import android.content.Context
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.example.mycall.data.sim.SIMAccount

/**
 * Helper class để quản lý SIM và lưu trữ cấu hình SIM cho từng số
 */
class SIMHelper(private val context: Context) {
    
    private val subscriptionManager = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as SubscriptionManager
    private val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
    private val sharedPrefs = context.getSharedPreferences("sim_config", Context.MODE_PRIVATE)
    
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
}
