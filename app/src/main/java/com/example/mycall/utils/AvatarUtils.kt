package com.example.mycall.utils

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.widget.ImageView

object AvatarUtils {
    
    /**
     * Tạo avatar với initials từ tên liên hệ
     */
    fun setAvatarWithInitials(imageView: ImageView, name: String, size: Int = 120) {
        val initials = generateInitials(name)
        val avatarBitmap = createAvatarBitmap(initials, size)
        imageView.setImageBitmap(avatarBitmap)
    }
    
    /**
     * Tạo avatar với initials từ tên liên hệ (phiên bản nhỏ hơn cho list items)
     */
    fun setSmallAvatarWithInitials(imageView: ImageView, name: String, size: Int = 48) {
        val initials = generateInitials(name)
        val avatarBitmap = createAvatarBitmap(initials, size)
        imageView.setImageBitmap(avatarBitmap)
    }
    
    /**
     * Tạo initials từ tên liên hệ
     */
    private fun generateInitials(name: String): String {
        if (name.isBlank()) return "??"
        
        val words = name.trim().split("\\s+".toRegex())
        return when {
            words.isEmpty() -> "??"
            words.size == 1 -> {
                val firstWord = words[0]
                if (firstWord.length >= 2) {
                    firstWord.substring(0, 2).uppercase()
                } else {
                    firstWord.uppercase() + "?"
                }
            }
            else -> {
                val firstInitial = words[0].firstOrNull()?.uppercaseChar() ?: '?'
                val secondInitial = words[1].firstOrNull()?.uppercaseChar() ?: '?'
                "$firstInitial$secondInitial"
            }
        }
    }
    
    /**
     * Tạo bitmap avatar với initials
     */
    private fun createAvatarBitmap(initials: String, size: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        
        // Background circle
        val paint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#757575") // Same color as avatar_background
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
        
        // Text
        val textSize = (size * 0.3f).coerceAtLeast(12f) // Responsive text size
        val textPaint = Paint().apply {
            isAntiAlias = true
            color = Color.WHITE
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        
        // Center the text
        val textBounds = Rect()
        textPaint.getTextBounds(initials, 0, initials.length, textBounds)
        val x = size / 2f
        val y = size / 2f + textBounds.height() / 2f
        
        canvas.drawText(initials, x, y, textPaint)
        
        return bitmap
    }
}
