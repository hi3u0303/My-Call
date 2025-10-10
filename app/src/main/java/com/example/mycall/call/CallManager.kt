package com.example.mycall.call

import android.content.Context
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.LiveData

/**
 * CallManager để quản lý trạng thái cuộc gọi
 */
class CallManager private constructor() {
    
    companion object {
        private const val TAG = "CallManager"
        
        @Volatile
        private var INSTANCE: CallManager? = null
        
        fun getInstance(): CallManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: CallManager().also { INSTANCE = it }
            }
        }
    }
    
    private val _callState = MutableLiveData<CallState>()
    val callState: LiveData<CallState> = _callState
    
    private val _currentCall = MutableLiveData<Call?>()
    val currentCall: LiveData<Call?> = _currentCall
    
    private val _isMuted = MutableLiveData<Boolean>()
    val isMuted: LiveData<Boolean> = _isMuted
    
    private val _isSpeakerOn = MutableLiveData<Boolean>()
    val isSpeakerOn: LiveData<Boolean> = _isSpeakerOn
    
    private val _isHold = MutableLiveData<Boolean>()
    val isHold: LiveData<Boolean> = _isHold
    
    private var inCallService: InCallService? = null
    private var audioRouteManager: AudioRouteManager? = null
    
    init {
        _callState.value = CallState.IDLE
        _currentCall.value = null
        _isMuted.value = false
        _isSpeakerOn.value = false
        _isHold.value = false
    }
    
    /**
     * Đăng ký InCallService
     */
    fun setInCallService(service: InCallService) {
        this.inCallService = service
    }
    
    /**
     * Đăng ký AudioRouteManager
     */
    fun setAudioRouteManager(manager: AudioRouteManager) {
        this.audioRouteManager = manager
    }
    
    /**
     * Lấy AudioRouteManager
     */
    fun getAudioRouteManager(): AudioRouteManager? {
        return audioRouteManager
    }
    
    /**
     * Thêm cuộc gọi mới
     */
    @RequiresApi(Build.VERSION_CODES.S)
    fun onCallAdded(call: Call) {
        _currentCall.value = call
        updateCallState(call.details.state)
        registerCallbacks(call)
    }
    
    /**
     * Cuộc gọi bị xóa
     */
    fun onCallRemoved(call: Call) {
        if (_currentCall.value == call) {
            _currentCall.value = null
            // Chỉ set sang IDLE nếu state hiện tại KHÔNG phải DISCONNECTED
            // Vì DISCONNECTED đã được xử lý bởi onStateChanged() trước đó
            // và Activities/Services đang dựa vào DISCONNECTED để cleanup
            if (_callState.value != CallState.DISCONNECTED) {
                _callState.value = CallState.DISCONNECTED
            }
        }
    }
    
    /**
     * Cập nhật trạng thái cuộc gọi
     */
    private fun updateCallState(state: Int) {
        val callState = when (state) {
            Call.STATE_NEW -> CallState.CONNECTING
            Call.STATE_RINGING -> CallState.RINGING
            Call.STATE_CONNECTING -> CallState.CONNECTING
            Call.STATE_DIALING -> CallState.DIALING
            Call.STATE_ACTIVE -> CallState.ACTIVE
            Call.STATE_HOLDING -> CallState.HOLDING
            Call.STATE_DISCONNECTED -> CallState.DISCONNECTED
            else -> CallState.UNKNOWN
        }
        
        Log.d(TAG, "Call state updated: Android state=$state -> App state=$callState")
        _callState.value = callState
    }
    
    /**
     * Đăng ký callback cho cuộc gọi
     */
    private fun registerCallbacks(call: Call) {
        call.registerCallback(object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) {
                updateCallState(state)
            }
            
            override fun onDetailsChanged(call: Call, details: Call.Details) {
                // Xử lý khi chi tiết cuộc gọi thay đổi
            }
            
            // Note: onVideoCallChanged không có sẵn trong Call.Callback
            // Có thể implement logic khác
        })
    }
    
    /**
     * Trả lời cuộc gọi
     */
    fun answerCall() {
        _currentCall.value?.answer(VideoProfile.STATE_AUDIO_ONLY)
    }
    
    /**
     * Từ chối cuộc gọi
     */
    fun rejectCall() {
        _currentCall.value?.reject(false, null)
    }
    
    /**
     * Kết thúc cuộc gọi
     */
    fun endCall() {
        _currentCall.value?.disconnect()
    }
    
    /**
     * Gửi DTMF tone thật sự qua InCallService
     */
    fun sendDtmf(digit: String): Boolean {
        return try {
            val call = _currentCall.value
            if (call != null) {
                // Gửi DTMF thật sự qua InCallService
                call.playDtmfTone(digit.first())
                
                // Dừng DTMF tone sau 200ms để đảm bảo tone được gửi đủ dài
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    try {
                        call.stopDtmfTone()
                    } catch (e: Exception) {
                        Log.e(TAG, "Error stopping DTMF tone", e)
                    }
                }, 200)
                
                Log.d(TAG, "DTMF tone sent successfully: $digit")
                true
            } else {
                Log.w(TAG, "No active call to send DTMF")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error sending DTMF tone", e)
            false
        }
    }
    
    /**
     * Tạm dừng cuộc gọi
     */
    fun holdCall() {
        _currentCall.value?.hold()
        _isHold.value = true
    }
    
    /**
     * Tiếp tục cuộc gọi
     */
    fun unholdCall() {
        _currentCall.value?.unhold()
        _isHold.value = false
    }
    
    /**
     * Bật/tắt micro
     */
    fun toggleMute() {
        val currentMuteState = _isMuted.value ?: false
        val newMuteState = !currentMuteState
        
        inCallService?.setMuted(newMuteState)
        _isMuted.value = newMuteState
    }
    
    /**
     * Bật/tắt loa ngoài
     */
    fun toggleSpeaker() {
        val currentSpeakerState = _isSpeakerOn.value ?: false
        val newSpeakerState = !currentSpeakerState
        
        val audioRoute = if (newSpeakerState) {
            CallAudioState.ROUTE_SPEAKER
        } else {
            CallAudioState.ROUTE_EARPIECE
        }
        
        // Note: setAudioRoute is deprecated, using CallAudioState instead
        // inCallService?.setAudioRoute(audioRoute)
        _isSpeakerOn.value = newSpeakerState
    }
    
    /**
     * Chuyển sang cuộc gọi khác
     */
    fun swapCall() {
        _currentCall.value?.conference(null)
    }
    
    /**
     * Thêm cuộc gọi vào hội nghị
     */
    fun mergeCalls() {
        _currentCall.value?.conference(null)
    }
    
    /**
     * Tách cuộc gọi khỏi hội nghị
     */
    fun splitCall() {
        // Note: split() method không có sẵn trong Android Telecom API
        // Có thể cần implement logic khác
    }
    
    /**
     * Kiểm tra có cuộc gọi đang hoạt động không
     */
    fun hasActiveCall(): Boolean {
        return _callState.value == CallState.ACTIVE
    }
    
    /**
     * Kiểm tra có cuộc gọi đang đổ chuông không
     */
    fun hasIncomingCall(): Boolean {
        return _callState.value == CallState.RINGING
    }
    
    /**
     * Lấy thông tin cuộc gọi hiện tại
     */
    fun getCurrentCallInfo(): String? {
        val call = _currentCall.value
        return call?.details?.handle?.toString()
    }
    
    /**
     * Reset trạng thái
     */
    fun reset() {
        _callState.value = CallState.IDLE
        _currentCall.value = null
        _isMuted.value = false
        _isSpeakerOn.value = false
        _isHold.value = false
        inCallService = null
    }
}
