package com.example.mycall.data.sim

import android.telephony.SubscriptionInfo
import android.telephony.SubscriptionManager

/**
 * Model để quản lý thông tin SIM
 */
data class SIMAccount(
    val subscriptionId: Int,
    val displayName: String,
    val carrierName: String,
    val phoneNumber: String?,
    val isActive: Boolean,
    val slotIndex: Int,
    val iconTint: Int
) {
    companion object {
        fun fromSubscriptionInfo(info: SubscriptionInfo): SIMAccount {
            return SIMAccount(
                subscriptionId = info.subscriptionId,
                displayName = info.displayName?.toString() ?: "SIM ${info.simSlotIndex + 1}",
                carrierName = info.carrierName?.toString() ?: "Unknown Carrier",
                phoneNumber = info.number?.toString(),
                isActive = true, // Note: isActive không có sẵn trong SubscriptionInfo
                slotIndex = info.simSlotIndex,
                iconTint = info.iconTint
            )
        }
        
        fun getDefaultSIM(): SIMAccount {
            return SIMAccount(
                subscriptionId = SubscriptionManager.INVALID_SUBSCRIPTION_ID,
                displayName = "Default SIM",
                carrierName = "System Default",
                phoneNumber = null,
                isActive = true,
                slotIndex = -1,
                iconTint = 0
            )
        }
    }
}
