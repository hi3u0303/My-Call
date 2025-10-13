package com.example.mycall.ui.wallpaper

import android.content.Context
import android.content.SharedPreferences
import com.example.mycall.ui.wallpaper.model.WallpaperItem

/**
 * Utility class để quản lý wallpaper đã chọn
 */
object WallpaperManager {
    
    private const val PREFS_NAME = "wallpaper_prefs"
    private const val KEY_SELECTED_WALLPAPER_DRAWABLE = "selected_wallpaper_drawable"
    private const val KEY_SELECTED_WALLPAPER_NAME = "selected_wallpaper_name"
    private const val KEY_SELECTED_WALLPAPER_ISDARK = "selected_wallpaper_isdark"
    
    /**
     * Lưu wallpaper đã chọn vào SharedPreferences
     */
    fun saveSelectedWallpaper(context: Context, wallpaper: WallpaperItem) {
        val sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sharedPreferences.edit().apply {
            putString(KEY_SELECTED_WALLPAPER_DRAWABLE, wallpaper.drawableName)
            putString(KEY_SELECTED_WALLPAPER_NAME, wallpaper.name)
            putBoolean(KEY_SELECTED_WALLPAPER_ISDARK, wallpaper.isDark)
            apply()
        }
    }
    
    /**
     * Lấy wallpaper đã lưu từ SharedPreferences
     */
    fun getSelectedWallpaper(context: Context): WallpaperItem? {
        val sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val drawableName = sharedPreferences.getString(KEY_SELECTED_WALLPAPER_DRAWABLE, null)
        val name = sharedPreferences.getString(KEY_SELECTED_WALLPAPER_NAME, null)
        val isDark = sharedPreferences.getBoolean(KEY_SELECTED_WALLPAPER_ISDARK, true)
        
        return if (drawableName != null && name != null) {
            WallpaperItem(
                drawableName = drawableName,
                name = name,
                isDark = isDark
            )
        } else null
    }
    
    /**
     * Kiểm tra xem có wallpaper nào đã được lưu không
     */
    fun hasSelectedWallpaper(context: Context): Boolean {
        val sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return sharedPreferences.getString(KEY_SELECTED_WALLPAPER_DRAWABLE, null) != null
    }
    
    /**
     * Xóa wallpaper đã lưu
     */
    fun clearSelectedWallpaper(context: Context) {
        val sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sharedPreferences.edit().apply {
            remove(KEY_SELECTED_WALLPAPER_DRAWABLE)
            remove(KEY_SELECTED_WALLPAPER_NAME)
            remove(KEY_SELECTED_WALLPAPER_ISDARK)
            apply()
        }
    }
}
