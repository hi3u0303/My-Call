package com.example.mycall.call

import android.content.Context
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.LiveData

/**
 * AudioRouteManager để quản lý audio route trong cuộc gọi
 */
class AudioRouteManager(private val context: Context) {
    
    private val _currentAudioRoute = MutableLiveData<AudioRoute>()
    val currentAudioRoute: LiveData<AudioRoute> = _currentAudioRoute
    
    private val _availableRoutes = MutableLiveData<List<AudioRoute>>()
    val availableRoutes: LiveData<List<AudioRoute>> = _availableRoutes
    
    private val _isMuted = MutableLiveData<Boolean>()
    val isMuted: LiveData<Boolean> = _isMuted
    
    private var inCallService: InCallService? = null
    
    init {
        _currentAudioRoute.value = AudioRoute.getDefault()
        _availableRoutes.value = listOf(AudioRoute.EARPIECE, AudioRoute.SPEAKER)
        _isMuted.value = false
    }
    
    /**
     * Đăng ký InCallService
     */
    fun setInCallService(service: InCallService) {
        this.inCallService = service
    }
    
    /**
     * Cập nhật trạng thái audio
     */
    fun updateAudioState(audioState: CallAudioState?) {
        audioState?.let { state ->
            // Cập nhật audio route hiện tại
            val currentRoute = AudioRoute.fromRoute(state.route)
            if (currentRoute != null) {
                _currentAudioRoute.value = currentRoute
            }
            
            // Cập nhật danh sách route có sẵn
            val available = AudioRoute.getAvailableRoutes(state.supportedRouteMask)
            _availableRoutes.value = available
            
            // Cập nhật trạng thái mute
            _isMuted.value = state.isMuted
        }
    }
    
    /**
     * Chuyển đổi audio route
     */
    fun switchAudioRoute(route: AudioRoute): Boolean {
        return try {
            Log.d(TAG, "Attempting to switch audio route to: ${route.name} (route: ${route.route})")
            
            // Sử dụng InCallService để thay đổi audio route
            inCallService?.setAudioRoute(route.route)
            _currentAudioRoute.value = route
            
            Log.d(TAG, "Audio route switched to: ${route.name}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error switching audio route", e)
            false
        }
    }
    
    /**
     * Chuyển đổi giữa loa ngoài và tai nghe
     */
    fun toggleSpeaker(): Boolean {
        val currentRoute = _currentAudioRoute.value ?: AudioRoute.EARPIECE
        val newRoute = if (currentRoute == AudioRoute.SPEAKER) {
            AudioRoute.EARPIECE
        } else {
            AudioRoute.SPEAKER
        }
        
        Log.d(TAG, "Toggle speaker: ${currentRoute.name} -> ${newRoute.name}")
        Log.d(TAG, "InCallService available: ${inCallService != null}")
        
        return switchAudioRoute(newRoute)
    }
    
    /**
     * Chuyển sang Bluetooth nếu có
     */
    fun switchToBluetooth(): Boolean {
        val available = _availableRoutes.value ?: emptyList()
        val bluetoothRoute = available.find { it == AudioRoute.BLUETOOTH }
        
        return if (bluetoothRoute != null) {
            switchAudioRoute(bluetoothRoute)
        } else {
            Log.w(TAG, "Bluetooth route not available")
            false
        }
    }
    
    /**
     * Chuyển sang tai nghe có dây nếu có
     */
    fun switchToWiredHeadset(): Boolean {
        val available = _availableRoutes.value ?: emptyList()
        val wiredRoute = available.find { it == AudioRoute.WIRED_HEADSET }
        
        return if (wiredRoute != null) {
            switchAudioRoute(wiredRoute)
        } else {
            Log.w(TAG, "Wired headset route not available")
            false
        }
    }
    
    /**
     * Bật/tắt micro
     */
    fun toggleMute(): Boolean {
        return try {
            val currentMuteState = _isMuted.value ?: false
            val newMuteState = !currentMuteState
            
            inCallService?.setMuted(newMuteState)
            _isMuted.value = newMuteState
            
            Log.d(TAG, "Mute toggled to: $newMuteState")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error toggling mute", e)
            false
        }
    }
    
    /**
     * Kiểm tra route có sẵn không
     */
    fun isRouteAvailable(route: AudioRoute): Boolean {
        val available = _availableRoutes.value ?: emptyList()
        return available.contains(route)
    }
    
    /**
     * Lấy route tiếp theo trong danh sách
     */
    fun getNextRoute(): AudioRoute? {
        val available = _availableRoutes.value ?: emptyList()
        val current = _currentAudioRoute.value ?: AudioRoute.EARPIECE
        
        val currentIndex = available.indexOf(current)
        val nextIndex = (currentIndex + 1) % available.size
        
        return available.getOrNull(nextIndex)
    }
    
    /**
     * Reset về trạng thái mặc định
     */
    fun reset() {
        _currentAudioRoute.value = AudioRoute.getDefault()
        _availableRoutes.value = listOf(AudioRoute.EARPIECE, AudioRoute.SPEAKER)
        _isMuted.value = false
        inCallService = null
    }
    
    companion object {
        private const val TAG = "AudioRouteManager"
    }
}
