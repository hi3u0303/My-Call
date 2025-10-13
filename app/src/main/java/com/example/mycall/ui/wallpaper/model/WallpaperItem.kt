package com.example.mycall.ui.wallpaper.model

data class WallpaperItem(
    val drawableName: String,  // Tên của drawable resource (e.g., "bg_theme1")
    val name: String,          // Tên hiển thị cho người dùng
    val isDark: Boolean = true  // true = nền sáng (text đen), false = nền tối (text trắng)
)
