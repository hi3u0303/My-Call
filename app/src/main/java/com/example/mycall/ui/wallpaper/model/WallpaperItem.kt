package com.example.mycall.ui.wallpaper.model

data class WallpaperItem(
    val id: Int,
    val name: String,
    val imageUrl: String,
    val thumbnailUrl: String? = null // Optional thumbnail for faster loading
)
