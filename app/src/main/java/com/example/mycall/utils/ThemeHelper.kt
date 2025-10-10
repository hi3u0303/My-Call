package com.example.mycall.utils

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

object ThemeHelper {
    
    private const val PREFS_NAME = "app_settings"
    private const val KEY_THEME = "app_theme"
    
    const val THEME_LIGHT = "light"
    const val THEME_DARK = "dark"
    const val THEME_SYSTEM = "system"
    
    /**
     * Áp dụng theme đã lưu
     */
    fun applyTheme(context: Context) {
        val theme = getSavedTheme(context)
        applyTheme(theme)
    }
    
    /**
     * Áp dụng theme cụ thể
     */
    fun applyTheme(theme: String) {
        when (theme) {
            THEME_LIGHT -> {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }
            THEME_DARK -> {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            }
            THEME_SYSTEM -> {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
            }
        }
    }
    
    /**
     * Lưu theme vào SharedPreferences
     */
    fun saveTheme(context: Context, theme: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_THEME, theme).apply()
    }
    
    /**
     * Lấy theme đã lưu
     */
    fun getSavedTheme(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_THEME, THEME_SYSTEM) ?: THEME_SYSTEM
    }
    
    /**
     * Lấy tên theme hiển thị
     */
    fun getThemeDisplayName(theme: String): String {
        return when (theme) {
            THEME_LIGHT -> "Light (Sáng)"
            THEME_DARK -> "Dark (Tối)"
            THEME_SYSTEM -> "System Default"
            else -> "System Default"
        }
    }
}

