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
        
        Log.d(TAG, "=== SCREENING INCOMING CALL ===")
        Log.d(TAG, "From: $phoneNumber")
        Log.d(TAG, "Display Name: $callerDisplayName")
        Log.d(TAG, "Call State: ${callDetails.state}")
        Log.d(TAG, "Call Capabilities: ${callDetails.callCapabilities}")
        
        // Lấy thông tin chi tiết về số
        val numberInfo = callScreeningHelper.getNumberInfo(phoneNumber)
        val blockingMethod = callScreeningHelper.getBlockingMethod()
        
        Log.d(TAG, "Number Info: $numberInfo")
        Log.d(TAG, "Blocking Method: $blockingMethod")
        
        // Kiểm tra số khẩn cấp - luôn cho phép
        if (numberInfo.isEmergency) {
            Log.d(TAG, "✅ EMERGENCY NUMBER - ALLOWING CALL: $phoneNumber")
            allowCall(callDetails, phoneNumber, callerDisplayName)
            return
        }
        
        // Kiểm tra số bị chặn - TỪ CHỐI TẤT CẢ
        if (numberInfo.isBlocked) {
            Log.w(TAG, "🚫 BLOCKED NUMBER - REJECTING CALL: $phoneNumber")
            Log.w(TAG, "Blocking method: $blockingMethod")
            blockCall(callDetails, phoneNumber, blockingMethod)
            return
        }
        
        // Kiểm tra số spam
        if (numberInfo.isSpam) {
            Log.w(TAG, "⚠️ SPAM NUMBER - SILENCING CALL: $phoneNumber")
            spamCall(callDetails, phoneNumber)
            return
        }
        
        // Cho phép cuộc gọi
        Log.d(TAG, "✅ ALLOWING CALL: $phoneNumber")
        allowCall(callDetails, phoneNumber, callerDisplayName)
    }
    
    /**
     * Chặn cuộc gọi theo phương pháp được chọn
     * TỪ CHỐI TẤT CẢ cuộc gọi trong danh sách block callers
     */
    private fun blockCall(callDetails: Call.Details, phoneNumber: String, blockingMethod: String) {
        Log.w(TAG, "🚫 BLOCKING CALL - Method: $blockingMethod")
        
        val response = when (blockingMethod) {
            CallScreeningHelper.BLOCKING_METHOD_APP -> {
                // Ứng dụng tự reject - TỪ CHỐI HOÀN TOÀN
                Log.w(TAG, "App blocking: Rejecting call completely")
                CallResponse.Builder()
                    .setRejectCall(true)      // Từ chối cuộc gọi
                    .setSilenceCall(false)    // Không im lặng (để người gọi biết bị từ chối)
                    .setSkipCallLog(false)    // Ghi vào lịch sử cuộc gọi
                    .setSkipNotification(false) // Không hiển thị thông báo
                    .build()
            }
            CallScreeningHelper.BLOCKING_METHOD_SYSTEM -> {
                // Android hệ thống - TỪ CHỐI HOÀN TOÀN
                Log.w(TAG, "System blocking: Rejecting call completely")
                CallResponse.Builder()
                    .setRejectCall(true)      // Từ chối cuộc gọi
                    .setSilenceCall(false)    // Không im lặng
                    .setSkipCallLog(false)    // Ghi vào lịch sử
                    .setSkipNotification(false) // Không hiển thị thông báo
                    .build()
            }
            CallScreeningHelper.BLOCKING_METHOD_CARRIER -> {
                // Nhà mạng - TỪ CHỐI HOÀN TOÀN (cuộc gọi không bao giờ tới máy)
                Log.w(TAG, "Carrier blocking: Rejecting call completely")
                CallResponse.Builder()
                    .setRejectCall(true)      // Từ chối cuộc gọi
                    .setSilenceCall(true)     // Im lặng (vì đã bị chặn từ nhà mạng)
                    .setSkipCallLog(true)     // Không ghi vào lịch sử
                    .setSkipNotification(false) // Không hiển thị thông báo
                    .build()
            }
            else -> {
                // Mặc định - TỪ CHỐI HOÀN TOÀN
                Log.w(TAG, "Default blocking: Rejecting call completely")
                CallResponse.Builder()
                    .setRejectCall(true)      // Từ chối cuộc gọi
                    .setSilenceCall(false)    // Không im lặng
                    .setSkipCallLog(false)    // Ghi vào lịch sử
                    .setSkipNotification(false) // Không hiển thị thông báo
                    .build()
            }
        }
        
        // Gửi phản hồi từ chối cuộc gọi
        respondToCall(callDetails, response)
        
        // Log kết quả
        Log.w(TAG, "✅ CALL BLOCKED SUCCESSFULLY: $phoneNumber")
        Log.w(TAG, "Response: rejectCall=${response.rejectCall}, silenceCall=${response.silenceCall}")
    }
    
    /**
     * Xử lý cuộc gọi spam - Im lặng nhưng vẫn cho phép
     */
    private fun spamCall(callDetails: Call.Details, phoneNumber: String) {
        Log.w(TAG, "⚠️ SPAM CALL - Silencing: $phoneNumber")
        
        val response = CallResponse.Builder()
            .setRejectCall(false)     // Không từ chối (để có thể trả lời nếu cần)
            .setSilenceCall(true)     // Im lặng (không có tiếng chuông)
            .setSkipCallLog(false)    // Vẫn ghi vào lịch sử
            .setSkipNotification(false) // Vẫn hiển thị thông báo
            .build()
            
        respondToCall(callDetails, response)
        
        Log.w(TAG, "✅ SPAM CALL SILENCED: $phoneNumber")
    }
    
    /**
     * Cho phép cuộc gọi - Hiển thị bình thường
     */
    private fun allowCall(callDetails: Call.Details, phoneNumber: String, callerDisplayName: String) {
        Log.d(TAG, "✅ ALLOWING CALL - Normal processing: $phoneNumber")
        
        val response = CallResponse.Builder()
            .setRejectCall(false)      // Không từ chối
            .setSilenceCall(false)     // Không im lặng (có tiếng chuông)
            .setSkipCallLog(false)     // Ghi vào lịch sử
            .setSkipNotification(false) // Hiển thị thông báo
            .build()
            
        respondToCall(callDetails, response)
        
        // Hiển thị thông báo cuộc gọi đến
        showIncomingCallNotification(phoneNumber, callerDisplayName)
        
        Log.d(TAG, "✅ CALL ALLOWED: $phoneNumber")
    }
    
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    private fun showIncomingCallNotification(phoneNumber: String, callerDisplayName: String) {
        Log.d(TAG, "📱 SHOWING INCOMING CALL NOTIFICATION")
        Log.d(TAG, "Phone: $phoneNumber")
        Log.d(TAG, "Display Name: $callerDisplayName")
        
        val notificationManager = CallNotificationManager(this)
        val currentSIM = simHelper.getDefaultSIMForCall()
        
        Log.d(TAG, "SIM: ${currentSIM.displayName}")
        
        notificationManager.showIncomingCallNotification(
            callerName = callerDisplayName.ifEmpty { phoneNumber },
            callerNumber = phoneNumber,
            simName = currentSIM.displayName
        )
        
        Log.d(TAG, "✅ INCOMING CALL NOTIFICATION SHOWN")
    }
    
    companion object {
        private const val TAG = "CallScreeningService"
    }
}
