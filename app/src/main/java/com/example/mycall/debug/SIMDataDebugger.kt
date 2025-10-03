package com.example.mycall.debug

import android.content.Context
import android.content.pm.PackageManager
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.mycall.data.sim.SIMHelper
import com.example.mycall.data.sim.SIMAccount

/**
 * Debug helper để kiểm tra dữ liệu SIM
 */
class SIMDataDebugger(private val context: Context) {
    
    private val simHelper = SIMHelper(context)
    private val subscriptionManager = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as SubscriptionManager
    private val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
    
    companion object {
        private const val TAG = "SIMDataDebugger"
    }
    
    /**
     * Debug toàn bộ thông tin SIM
     */
    fun debugAllSIMInfo(): String {
        val report = StringBuilder()
        report.appendLine("=== SIM DATA DEBUG REPORT ===")
        report.appendLine()
        
        // Kiểm tra quyền
        report.appendLine("📋 PERMISSIONS:")
        report.appendLine("  - READ_PHONE_STATE: ${hasPhoneStatePermission()}")
        report.appendLine("  - READ_CONTACTS: ${hasContactsPermission()}")
        report.appendLine()
        
        // Thông tin SIM cơ bản
        report.appendLine("📱 BASIC SIM INFO:")
        val basicSIMs = simHelper.getAvailableSIMCards()
        basicSIMs.forEachIndexed { index, sim ->
            report.appendLine("  SIM $index:")
            report.appendLine("    - Display Name: ${sim.displayName}")
            report.appendLine("    - Subscription ID: ${sim.subscriptionId}")
            report.appendLine("    - Slot Index: ${sim.slotIndex}")
            report.appendLine("    - Carrier: ${sim.carrierName}")
            report.appendLine("    - Phone Number: ${sim.phoneNumber ?: "N/A"}")
            report.appendLine("    - Is Active: ${sim.isActive}")
        }
        report.appendLine()
        
        // Thông tin SIM chi tiết (nếu có quyền)
        if (hasPhoneStatePermission()) {
            report.appendLine("📱 DETAILED SIM INFO:")
            val detailedSIMs = simHelper.getDetailedSIMInfo()
            detailedSIMs.forEachIndexed { index, sim ->
                report.appendLine("  SIM $index:")
                report.appendLine("    - Display Name: ${sim.displayName}")
                report.appendLine("    - Subscription ID: ${sim.subscriptionId}")
                report.appendLine("    - Slot Index: ${sim.slotIndex}")
                report.appendLine("    - Carrier: ${sim.carrierName}")
                report.appendLine("    - Phone Number: ${sim.phoneNumber ?: "N/A"}")
                report.appendLine("    - Is Active: ${sim.isActive}")
            }
            report.appendLine()
        }
        
        // Thông tin hệ thống
        report.appendLine("🔧 SYSTEM INFO:")
        report.appendLine("  - Dual SIM: ${simHelper.isDualSIM()}")
        report.appendLine("  - Network Operator: ${telephonyManager.networkOperatorName ?: "N/A"}")
        report.appendLine("  - Network Country: ${telephonyManager.networkCountryIso ?: "N/A"}")
        report.appendLine("  - SIM State: ${telephonyManager.simState}")
        report.appendLine()
        
        // Thông tin subscription
        if (hasPhoneStatePermission()) {
            report.appendLine("📋 SUBSCRIPTION INFO:")
            try {
                val subscriptionInfoList = subscriptionManager.activeSubscriptionInfoList
                subscriptionInfoList?.forEachIndexed { index, info ->
                    report.appendLine("  Subscription $index:")
                    report.appendLine("    - ID: ${info.subscriptionId}")
                    report.appendLine("    - Display Name: ${info.displayName}")
                    report.appendLine("    - Carrier Name: ${info.carrierName}")
                    report.appendLine("    - Number: ${info.number ?: "N/A"}")
                    report.appendLine("    - Slot Index: ${info.simSlotIndex}")
                    report.appendLine("    - Icon Tint: ${info.iconTint}")
                }
            } catch (e: Exception) {
                report.appendLine("  Error getting subscription info: ${e.message}")
            }
            report.appendLine()
        }
        
        // Thông tin block callers
        report.appendLine("🚫 BLOCK CALLERS INFO:")
        val simBlockingInfo = simHelper.getSIMInfoForBlocking()
        report.appendLine("  - Available SIMs: ${simBlockingInfo.availableSIMs.size}")
        report.appendLine("  - Is Dual SIM: ${simBlockingInfo.isDualSIM}")
        report.appendLine("  - Current Carrier: ${simBlockingInfo.currentCarrier}")
        report.appendLine("  - Has Phone State Permission: ${simBlockingInfo.hasPhoneStatePermission}")
        report.appendLine()
        
        return report.toString()
    }
    
    /**
     * Kiểm tra quyền READ_PHONE_STATE
     */
    private fun hasPhoneStatePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Kiểm tra quyền READ_CONTACTS
     */
    private fun hasContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Test mapping SIM với PhoneAccountHandle
     */
    fun testSIMToPhoneAccountMapping(): String {
        val report = StringBuilder()
        report.appendLine("=== SIM TO PHONE ACCOUNT MAPPING TEST ===")
        report.appendLine()
        
        val availableSIMs = simHelper.getAvailableSIMCards()
        availableSIMs.forEach { sim ->
            report.appendLine("Testing SIM: ${sim.displayName} (ID: ${sim.subscriptionId})")
            
            // Test mapping (cần implement trong CallOutgoingManager)
            // val callOutgoingManager = CallOutgoingManager(context)
            // val mappingSuccess = callOutgoingManager.testSIMToPhoneAccountMapping(sim)
            // report.appendLine("  Mapping result: ${if (mappingSuccess) "✅ Success" else "❌ Failed"}")
        }
        
        return report.toString()
    }
}
