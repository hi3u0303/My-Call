package com.example.mycall.call

import android.telecom.CallAudioState
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.mycall.R

/**
 * Enum để quản lý các loại audio route
 */
enum class AudioRoute(
    val route: Int, 
    @StringRes val stringRes: Int, 
    @DrawableRes val iconRes: Int
) {
    SPEAKER(
        CallAudioState.ROUTE_SPEAKER, 
        R.string.audio_route_speaker, 
        R.drawable.ic_speaker
    ),
    EARPIECE(
        CallAudioState.ROUTE_EARPIECE, 
        R.string.audio_route_earpiece, 
        R.drawable.ic_btn_call
    ),
    BLUETOOTH(
        CallAudioState.ROUTE_BLUETOOTH,
        R.string.audio_route_bluetooth,
        R.drawable.ic_btn_call
    ),
    WIRED_HEADSET(
        CallAudioState.ROUTE_WIRED_HEADSET,
        R.string.audio_route_wired_headset,
        R.drawable.ic_btn_call
    ),
    WIRED_OR_EARPIECE(
        CallAudioState.ROUTE_WIRED_OR_EARPIECE,
        R.string.audio_route_wired_or_earpiece,
        R.drawable.ic_btn_call
    );
    
    companion object {
        /**
         * Lấy AudioRoute từ route value
         */
        fun fromRoute(route: Int): AudioRoute? {
            return values().find { it.route == route }
        }
        
        /**
         * Lấy AudioRoute mặc định
         */
        fun getDefault(): AudioRoute = EARPIECE
        
        /**
         * Lấy danh sách audio route có sẵn
         */
        fun getAvailableRoutes(supportedRoutes: Int): List<AudioRoute> {
            return values().filter { (supportedRoutes and it.route) != 0 }
        }
    }
}
