package com.example.mycall.utils

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.widget.ImageView

/**
 * Utility class để tạo avatar với initials
 */
object AvatarUtils {
    
    /**
     * Tạo avatar với initials từ tên
     */
    fun setAvatarWithInitials(imageView: ImageView, displayName: String, size: Int = 60) {
        val initials = getInitials(displayName)
        val bitmap = createAvatarBitmap(initials, size)
        imageView.setImageDrawable(BitmapDrawable(imageView.context.resources, bitmap))
    }
    
    /**
     * Tạo avatar nhỏ với initials từ tên (cho list items)
     */
    fun setSmallAvatarWithInitials(imageView: ImageView, displayName: String) {
        val initials = getInitials(displayName)
        val bitmap = createAvatarBitmap(initials, 40) // Kích thước nhỏ hơn cho các mục danh sách
        imageView.setImageDrawable(BitmapDrawable(imageView.context.resources, bitmap))
    }
    
    /**
     * Lấy initials từ tên
     */
    private fun getInitials(displayName: String): String {
        val words = displayName.trim().split("\\s+".toRegex())
        return when {
            words.isEmpty() -> "?"
            words.size == 1 -> words[0].take(1).uppercase()
            else -> "${words[0].take(1)}${words.last().take(1)}".uppercase()
        }
    }
    
    /**
     * Tạo bitmap avatar với initials
     */
    private fun createAvatarBitmap(initials: String, size: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        
        // Vẽ background tròn
        val paint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#757575")
            style = Paint.Style.FILL
        }
        
        val centerX = size / 2f
        val centerY = size / 2f
        val radius = size / 2f
        
        canvas.drawCircle(centerX, centerY, radius, paint)
        
        // Vẽ text
        val textPaint = Paint().apply {
            isAntiAlias = true
            color = Color.WHITE
            textSize = size * 0.4f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        
        val textY = centerY + (textPaint.descent() - textPaint.ascent()) / 2 - textPaint.descent()
        canvas.drawText(initials, centerX, textY, textPaint)
        
        return bitmap
    }
}