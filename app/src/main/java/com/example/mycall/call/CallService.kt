package com.example.mycall.call

import android.content.Intent
import android.os.Bundle
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.util.Log
import com.example.mycall.ui.call.CallActivity
import com.example.mycall.ui.call.IncomingCallActivity
import android.provider.ContactsContract
import android.content.ContentResolver

/**
 * CallService - InCallService để xử lý cuộc gọi đang diễn ra
 */
class CallService : InCallService() {
    
    private var currentCall: Call? = null
    private lateinit var callManager: CallManager
    private lateinit var audioRouteManager: AudioRouteManager
    
    override fun onCreate() {
        super.onCreate()
        callManager = CallManager.getInstance()
        callManager.setInCallService(this)
        
        // Tạo AudioRouteManager và đăng ký với CallManager
        audioRouteManager = AudioRouteManager(this)
        callManager.setAudioRouteManager(audioRouteManager)
        
        Log.d(TAG, "CallService created")
    }
    
    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        currentCall = call
        Log.d(TAG, "Call added: ${call.details.handle}")
        
        // Đăng ký callback cho cuộc gọi
        call.registerCallback(callCallback)
        
        // Thông báo cho CallManager
        callManager.onCallAdded(call)
        
        // Cập nhật AudioRouteManager với InCallService
        audioRouteManager.setInCallService(this)
        
        // Khởi tạo audio state từ cuộc gọi hiện tại
        val currentAudioState = callAudioState
        audioRouteManager.updateAudioState(currentAudioState)
        
        // Hiển thị thông báo cuộc gọi đi nếu là cuộc gọi đi
        if (call.details.state != Call.STATE_RINGING) {
            showOutgoingCallNotification(call)
        }
        
        // Mở activity phù hợp dựa trên loại cuộc gọi
        openCallActivity(call)
    }
    
    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        Log.d(TAG, "Call removed: ${call.details.handle}")
        
        // Hủy đăng ký callback
        call.unregisterCallback(callCallback)
        
        // Thông báo cho CallManager
        callManager.onCallRemoved(call)
        
        if (currentCall == call) {
            currentCall = null
        }
    }
    
    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        super.onCallAudioStateChanged(audioState)
        Log.d(TAG, "Call audio state changed: ${audioState?.route}")
        
        // Cập nhật AudioRouteManager với audio state mới
        audioRouteManager.updateAudioState(audioState)
    }
    
    private fun openCallActivity(call: Call) {
        // Xử lý số điện thoại - loại bỏ "tel:" prefix nếu có
        val rawHandle = call.details.handle?.toString() ?: ""
        val phoneNumber = if (rawHandle.startsWith("tel:")) {
            rawHandle.substring(4) // Loại bỏ "tel:" prefix
        } else {
            rawHandle
        }
        
        // Lấy tên contact từ extras trước (nếu có)
        val extrasCallerName = call.details.extras?.getString("caller_display_name")
        
        // Tìm tên contact từ danh bạ nếu không có trong extras
        val contactName = if (extrasCallerName != null) {
            extrasCallerName
        } else {
            findContactName(phoneNumber)
        }
        
        val displayName = contactName ?: call.details.callerDisplayName ?: phoneNumber
        
        Log.d(TAG, "Raw handle: $rawHandle")
        Log.d(TAG, "Phone number: $phoneNumber")
        Log.d(TAG, "Extras caller name: $extrasCallerName")
        Log.d(TAG, "Contact name from DB: ${findContactName(phoneNumber)}")
        Log.d(TAG, "Final display name: $displayName")
        
        // Xác định loại cuộc gọi và mở activity phù hợp
        val isIncomingCall = call.details.state == Call.STATE_RINGING
        val activityClass = if (isIncomingCall) {
            IncomingCallActivity::class.java
        } else {
            CallActivity::class.java
        }
        
        val intent = Intent(this, activityClass).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or 
                   Intent.FLAG_ACTIVITY_CLEAR_TOP or
                   Intent.FLAG_ACTIVITY_SINGLE_TOP or
                   Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT
            putExtra(CallActivity.EXTRA_CALL_HANDLE, phoneNumber)
            putExtra(CallActivity.EXTRA_CALL_STATE, call.details.state)
            putExtra(CallActivity.EXTRA_CALL_DISPLAY_NAME, displayName)
            if (isIncomingCall) {
                putExtra("call_type", "incoming")
            } else {
                putExtra("call_type", "outgoing")
            }
        }
        startActivity(intent)
    }
    
    /**
     * Hiển thị thông báo cuộc gọi đi
     */
    private fun showOutgoingCallNotification(call: Call) {
        // Xử lý số điện thoại - loại bỏ "tel:" prefix nếu có
        val rawHandle = call.details.handle?.toString() ?: ""
        val phoneNumber = if (rawHandle.startsWith("tel:")) {
            rawHandle.substring(4) // Loại bỏ "tel:" prefix
        } else {
            rawHandle
        }
        
        // Lấy tên contact từ extras trước (nếu có)
        val extrasCallerName = call.details.extras?.getString("caller_display_name")
        
        // Tìm tên contact từ danh bạ nếu không có trong extras
        val contactName = if (extrasCallerName != null) {
            extrasCallerName
        } else {
            findContactName(phoneNumber)
        }
        
        val displayName = contactName ?: call.details.callerDisplayName ?: phoneNumber
        
        val notificationManager = CallNotificationManager(this)
        val simHelper = com.example.mycall.data.sim.SIMHelper(this)
        val currentSIM = simHelper.getDefaultSIMForCall()
        
        notificationManager.showOutgoingCallNotification(
            callerName = displayName,
            callerNumber = phoneNumber,
            simName = currentSIM.displayName
        )
        
        Log.d(TAG, "Outgoing call notification shown for: $phoneNumber with name: $displayName")
    }
    
    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            super.onStateChanged(call, state)
            Log.d(TAG, "Call state changed: $state")
            
            when (state) {
                Call.STATE_CONNECTING -> {
                    Log.d(TAG, "Call connecting...")
                }
                Call.STATE_RINGING -> {
                    Log.d(TAG, "Call ringing...")
                }
                Call.STATE_ACTIVE -> {
                    Log.d(TAG, "Call active")
                }
                Call.STATE_DISCONNECTED -> {
                    Log.d(TAG, "Call disconnected")
                    // Ẩn thông báo cuộc gọi đi khi kết thúc
                    val notificationManager = CallNotificationManager(this@CallService)
                    notificationManager.hideOutgoingCallNotification()
                    Log.d(TAG, "Outgoing call notification hidden")
                }
            }
        }
        
        override fun onDetailsChanged(call: Call, details: Call.Details) {
            super.onDetailsChanged(call, details)
            Log.d(TAG, "Call details changed")
        }
    }
    
    /**
     * Tìm kiếm tên contact trong danh bạ
     */
    private fun findContactName(phoneNumber: String?): String? {
        if (phoneNumber.isNullOrEmpty()) return null
        
        try {
            val contentResolver: ContentResolver = contentResolver
            
            // Thử tìm kiếm với số điện thoại gốc
            var contactName = searchContactByName(contentResolver, phoneNumber)
            if (!contactName.isNullOrEmpty()) {
                Log.d(TAG, "Found contact: $contactName for number: $phoneNumber")
                return contactName
            }
            
            // Thử tìm kiếm với số điện thoại đã chuẩn hóa (loại bỏ ký tự đặc biệt)
            val normalizedNumber = phoneNumber.replace(Regex("[^0-9+]"), "")
            if (normalizedNumber != phoneNumber) {
                contactName = searchContactByName(contentResolver, normalizedNumber)
                if (!contactName.isNullOrEmpty()) {
                    Log.d(TAG, "Found contact: $contactName for normalized number: $normalizedNumber")
                    return contactName
                }
            }
            
            // Thử tìm kiếm với số điện thoại có thêm +84 (mã quốc gia Việt Nam)
            if (!phoneNumber.startsWith("+")) {
                val withCountryCode = "+84$phoneNumber"
                contactName = searchContactByName(contentResolver, withCountryCode)
                if (!contactName.isNullOrEmpty()) {
                    Log.d(TAG, "Found contact: $contactName for number with country code: $withCountryCode")
                    return contactName
                }
            }
            
            Log.d(TAG, "No contact found for number: $phoneNumber")
            return null
            
        } catch (e: Exception) {
            Log.e(TAG, "Error looking up contact: ${e.message}")
            return null
        }
    }
    
    /**
     * Tìm kiếm contact theo số điện thoại
     */
    private fun searchContactByName(contentResolver: ContentResolver, phoneNumber: String): String? {
        val uri = ContactsContract.PhoneLookup.CONTENT_FILTER_URI
        val projection = arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME)
        val selection = ContactsContract.PhoneLookup.NUMBER + " = ?"
        val selectionArgs = arrayOf(phoneNumber)
        
        val cursor = contentResolver.query(uri, projection, selection, selectionArgs, null)
        
        cursor?.use {
            if (it.moveToFirst()) {
                val nameIndex = it.getColumnIndex(ContactsContract.PhoneLookup.DISPLAY_NAME)
                if (nameIndex >= 0) {
                    return it.getString(nameIndex)
                }
            }
        }
        
        return null
    }
    
    companion object {
        private const val TAG = "CallService"
    }
}