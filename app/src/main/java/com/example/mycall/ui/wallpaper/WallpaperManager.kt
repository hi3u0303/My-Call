package com.example.mycall.ui.wallpaper

import android.content.Context
import android.content.SharedPreferences
import com.example.mycall.ui.wallpaper.model.WallpaperItem

/**
 * Utility class để quản lý wallpaper đã chọn
 */
object WallpaperManager {
    
    private const val PREFS_NAME = "wallpaper_prefs"
    private const val KEY_SELECTED_WALLPAPER_URL = "selected_wallpaper_url"
    private const val KEY_SELECTED_WALLPAPER_NAME = "selected_wallpaper_name"
    
    /**
     * Lưu wallpaper đã chọn vào SharedPreferences
     */
    fun saveSelectedWallpaper(context: Context, wallpaper: WallpaperItem) {
        val sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sharedPreferences.edit().apply {
            putString(KEY_SELECTED_WALLPAPER_URL, wallpaper.imageUrl)
            putString(KEY_SELECTED_WALLPAPER_NAME, wallpaper.name)
            apply()
        }
    }
    
    /**
     * Lấy wallpaper đã lưu từ SharedPreferences
     */
    fun getSelectedWallpaper(context: Context): WallpaperItem? {
        val sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val url = sharedPreferences.getString(KEY_SELECTED_WALLPAPER_URL, null)
        val name = sharedPreferences.getString(KEY_SELECTED_WALLPAPER_NAME, null)
        
        return if (url != null && name != null) {
            WallpaperItem(
                id = -1, // Special ID for saved wallpaper
                name = name,
                imageUrl = url
            )
        } else null
    }
    
    /**
     * Kiểm tra xem có wallpaper nào đã được lưu không
     */
    fun hasSelectedWallpaper(context: Context): Boolean {
        val sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return sharedPreferences.getString(KEY_SELECTED_WALLPAPER_URL, null) != null
    }
    
    /**
     * Xóa wallpaper đã lưu
     */
    fun clearSelectedWallpaper(context: Context) {
        val sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sharedPreferences.edit().apply {
            remove(KEY_SELECTED_WALLPAPER_URL)
            remove(KEY_SELECTED_WALLPAPER_NAME)
            apply()
        }
    }
}
