package com.example.mycall.utils

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioManager

/**
 * Utility class để quản lý âm thanh bàn phím
 * Sử dụng AudioManager.playSoundEffect() để phát âm click mặc định của hệ thống
 */
class SoundManager private constructor(private val context: Context) {
    
    private val audioManager: AudioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val sharedPreferences: SharedPreferences = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
    
    companion object {
        @Volatile
        private var INSTANCE: SoundManager? = null
        
        fun getInstance(context: Context): SoundManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SoundManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
    
    /**
     * Kiểm tra xem âm thanh bàn phím có được bật không
     */
    fun isKeyboardSoundEnabled(): Boolean {
        return sharedPreferences.getBoolean("keyboard_sound", true)
    }
    
    /**
     * Phát âm thanh click cho bàn phím
     * Chỉ phát khi âm thanh được bật
     */
    fun playKeyClickSound() {
        val isEnabled = isKeyboardSoundEnabled()
        android.util.Log.d("SoundManager", "playKeyClickSound called, sound enabled: $isEnabled")
        if (isEnabled) {
            try {
                // Kiểm tra xem AudioManager có sẵn sàng không
                android.util.Log.d("SoundManager", "AudioManager mode: ${audioManager.mode}")
                android.util.Log.d("SoundManager", "AudioManager ringer mode: ${audioManager.ringerMode}")
                
                // Kiểm tra xem âm thanh hệ thống có bị tắt không
                val systemSoundEnabled = audioManager.ringerMode != AudioManager.RINGER_MODE_SILENT
                android.util.Log.d("SoundManager", "System sound enabled: $systemSoundEnabled")
                
                if (systemSoundEnabled) {
                    // Thử phát âm thanh với volume tối đa
                    audioManager.playSoundEffect(AudioManager.FX_KEY_CLICK, 1.0f)
                    android.util.Log.d("SoundManager", "Key click sound played successfully")
                } else {
                    android.util.Log.w("SoundManager", "System sound is disabled (silent mode)")
                    // Thử phát âm thanh ngay cả khi ở chế độ im lặng
                    try {
                        audioManager.playSoundEffect(AudioManager.FX_KEY_CLICK, 1.0f)
                        android.util.Log.d("SoundManager", "Key click sound played despite silent mode")
                    } catch (e: Exception) {
                        android.util.Log.w("SoundManager", "Could not play sound even in silent mode", e)
                    }
                }
            } catch (e: Exception) {
                // Ignore errors - âm thanh không quan trọng bằng chức năng chính
                android.util.Log.w("SoundManager", "Could not play key click sound", e)
            }
        } else {
            android.util.Log.d("SoundManager", "Key click sound disabled, not playing")
        }
    }
    
    /**
     * Phát âm thanh click cho nút xóa
     */
    fun playDeleteSound() {
        if (isKeyboardSoundEnabled()) {
            try {
                audioManager.playSoundEffect(AudioManager.FX_KEY_CLICK, 1.0f)
            } catch (e: Exception) {
                android.util.Log.w("SoundManager", "Could not play delete sound", e)
            }
        }
    }
    
    /**
     * Phát âm thanh click cho nút gọi
     */
    fun playCallSound() {
        if (isKeyboardSoundEnabled()) {
            try {
                audioManager.playSoundEffect(AudioManager.FX_KEY_CLICK, 1.0f)
            } catch (e: Exception) {
                android.util.Log.w("SoundManager", "Could not play call sound", e)
            }
        }
    }
}
