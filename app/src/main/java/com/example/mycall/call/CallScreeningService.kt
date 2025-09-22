package com.example.mycall.call

import android.Manifest
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.telecom.Call
import android.telecom.CallScreeningService
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import com.example.mycall.data.sim.SIMHelper

/**
 * CallScreeningService để lọc và xử lý cuộc gọi đến
 */
class CallScreeningService : CallScreeningService() {
    
    private lateinit var callScreeningHelper: CallScreeningHelper
    private lateinit var simHelper: SIMHelper
    
    override fun onCreate() {
        super.onCreate()
        callScreeningHelper = CallScreeningHelper(this)
        simHelper = SIMHelper(this)
        Log.d(TAG, "CallScreeningService created")
    }
    
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    @RequiresApi(Build.VERSION_CODES.Q)
    override fun onScreenCall(callDetails: Call.Details) {
        val handle = callDetails.handle
        val phoneNumber = handle?.toString() ?: ""
        val callerDisplayName = callDetails.callerDisplayName ?: ""
        
        Log.d(TAG, "Screening call from: $phoneNumber ($callerDisplayName)")
        
        // Kiểm tra số bị chặn
        if (callScreeningHelper.isBlockedNumber(phoneNumber)) {
            Log.d(TAG, "Blocking call from blocked number: $phoneNumber")
            val response = CallResponse.Builder()
                .setRejectCall(true)
                .setSilenceCall(false)
                .setSkipCallLog(false)
                .setSkipNotification(false)
                .build()
            respondToCall(callDetails, response)
            return
        }
        
        // Kiểm tra số spam
        if (callScreeningHelper.isSpamNumber(phoneNumber)) {
            Log.d(TAG, "Marking call as spam: $phoneNumber")
            val response = CallResponse.Builder()
                .setRejectCall(false)
                .setSilenceCall(true)
                .setSkipCallLog(false)
                .setSkipNotification(false)
                .build()
            respondToCall(callDetails, response)
            return
        }
        
        // Cho phép cuộc gọi và hiển thị thông báo
        val response = CallResponse.Builder()
            .setRejectCall(false)
            .setSilenceCall(false)
            .setSkipCallLog(false)
            .setSkipNotification(false)
            .build()
        respondToCall(callDetails, response)
        
        // Hiển thị thông báo cuộc gọi đến
        showIncomingCallNotification(phoneNumber, callerDisplayName)
    }
    
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    private fun showIncomingCallNotification(phoneNumber: String, callerDisplayName: String) {
        val notificationManager = CallNotificationManager(this)
        val currentSIM = simHelper.getDefaultSIMForCall()
        
        notificationManager.showIncomingCallNotification(
            callerName = callerDisplayName.ifEmpty { phoneNumber },
            callerNumber = phoneNumber,
            simName = currentSIM.displayName
        )
    }
    
    companion object {
        private const val TAG = "CallScreeningService"
    }
}
