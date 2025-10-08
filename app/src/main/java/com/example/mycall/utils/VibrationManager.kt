package com.example.mycall.utils

import android.content.Context
import android.content.SharedPreferences
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Utility class để quản lý rung trong ứng dụng
 * Sử dụng Vibrator để tạo rung khi người dùng tương tác
 */
class VibrationManager private constructor(private val context: Context) {
    
    private val vibrator: Vibrator = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        vibratorManager.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }
    
    private val sharedPreferences: SharedPreferences = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
    
    companion object {
        @Volatile
        private var INSTANCE: VibrationManager? = null
        
        fun getInstance(context: Context): VibrationManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: VibrationManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
    
    /**
     * Kiểm tra xem rung bàn phím có được bật không
     */
    fun isKeyboardVibrationEnabled(): Boolean {
        return sharedPreferences.getBoolean("keyboard_vibrate", true)
    }
    
    /**
     * Kiểm tra xem thiết bị có hỗ trợ rung không
     */
    fun hasVibrator(): Boolean {
        return vibrator.hasVibrator()
    }
    
    /**
     * Rung nhẹ khi nhấn nút
     */
    fun vibrateButtonClick() {
        if (isKeyboardVibrationEnabled() && hasVibrator()) {
            try {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(50)
                }
                android.util.Log.d("VibrationManager", "Button click vibration played")
            } catch (e: Exception) {
                android.util.Log.w("VibrationManager", "Could not vibrate button click", e)
            }
        } else {
            android.util.Log.d("VibrationManager", "Button click vibration disabled or not supported")
        }
    }
    
    /**
     * Rung dài hơn khi nhấn nút quan trọng (như nút gọi)
     */
    fun vibrateImportantButton() {
        if (isKeyboardVibrationEnabled() && hasVibrator()) {
            try {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(100, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(100)
                }
                android.util.Log.d("VibrationManager", "Important button vibration played")
            } catch (e: Exception) {
                android.util.Log.w("VibrationManager", "Could not vibrate important button", e)
            }
        } else {
            android.util.Log.d("VibrationManager", "Important button vibration disabled or not supported")
        }
    }
    
    /**
     * Rung khi nhập text
     */
    fun vibrateTextInput() {
        if (isKeyboardVibrationEnabled() && hasVibrator()) {
            try {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(30)
                }
                android.util.Log.d("VibrationManager", "Text input vibration played")
            } catch (e: Exception) {
                android.util.Log.w("VibrationManager", "Could not vibrate text input", e)
            }
        } else {
            android.util.Log.d("VibrationManager", "Text input vibration disabled or not supported")
        }
    }
    
    /**
     * Rung khi giữ nút
     */
    fun vibrateLongPress() {
        if (isKeyboardVibrationEnabled() && hasVibrator()) {
            try {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(200)
                }
                android.util.Log.d("VibrationManager", "Long press vibration played")
            } catch (e: Exception) {
                android.util.Log.w("VibrationManager", "Could not vibrate long press", e)
            }
        } else {
            android.util.Log.d("VibrationManager", "Long press vibration disabled or not supported")
        }
    }
}
