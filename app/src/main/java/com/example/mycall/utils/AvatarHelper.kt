package com.example.mycall.utils

import android.content.Context
import android.graphics.*
import android.util.TypedValue
import android.widget.ImageView
import com.example.mycall.data.contact.Contact
import android.util.Log
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions

/**
 * Helper class để tạo và hiển thị avatar cho contacts
 */
class AvatarHelper(private val context: Context) {
    
    companion object {
        private const val TAG = "AvatarHelper"
        
        // Màu sắc cho avatar background
        private val AVATAR_COLORS = arrayOf(
            Color.parseColor("#FF6B6B"), // Đỏ
            Color.parseColor("#4ECDC4"), // Xanh lá
            Color.parseColor("#45B7D1"), // Xanh dương
            Color.parseColor("#96CEB4"), // Xanh nhạt
            Color.parseColor("#FFEAA7"), // Vàng
            Color.parseColor("#DDA0DD"), // Tím
            Color.parseColor("#98D8C8"), // Xanh mint
            Color.parseColor("#F7DC6F"), // Vàng nhạt
            Color.parseColor("#FF9FF3"), // Hồng
            Color.parseColor("#54A0FF")  // Xanh dương đậm
        )
    }
    
    /**
     * Thiết lập avatar cho ImageView
     */
    fun setupAvatar(imageView: ImageView, contact: Contact) {
        when {
            // Nếu có ảnh từ contact
            !contact.photoUri.isNullOrEmpty() -> {
                loadContactPhoto(imageView, contact.photoUri!!)
            }
            // Nếu có tên contact, tạo avatar với chữ cái đầu
            contact.displayName.isNotEmpty() -> {
                val initials = Contact.getInitials(contact.displayName)
                val avatarBitmap = createInitialAvatar(initials, imageView)
                imageView.setImageBitmap(avatarBitmap)
                Log.d(TAG, "Using initial avatar for: ${contact.displayName} -> $initials")
            }
            // Mặc định cho số lạ
            else -> {
                imageView.setImageResource(com.example.mycall.R.drawable.ic_person)
                Log.d(TAG, "Using default avatar for unknown contact")
            }
        }
    }
    
    /**
     * Thiết lập avatar cho ImageView với tên và ảnh
     */
    fun setupAvatar(imageView: ImageView, name: String?, photoUri: String?) {
        when {
            // Nếu có ảnh từ contact
            !photoUri.isNullOrEmpty() -> {
                loadContactPhoto(imageView, photoUri)
            }
            // Nếu có tên contact, tạo avatar với chữ cái đầu
            !name.isNullOrEmpty() -> {
                val initials = Contact.getInitials(name)
                val avatarBitmap = createInitialAvatar(initials, imageView)
                imageView.setImageBitmap(avatarBitmap)
                Log.d(TAG, "Using initial avatar for: $name -> $initials")
            }
            // Mặc định cho số lạ
            else -> {
                imageView.setImageResource(com.example.mycall.R.drawable.ic_person)
                Log.d(TAG, "Using default avatar for unknown contact")
            }
        }
    }
    
    /**
     * Tạo avatar với chữ cái đầu từ tên
     */
    private fun createInitialAvatar(initials: String, imageView: ImageView): Bitmap {
        // Lấy kích thước thực của ImageView (theo dp)
        val size = getImageViewSizeInPixels(imageView)
        
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        
        // Màu nền ngẫu nhiên dựa trên initials
        val backgroundColor = getBackgroundColor(initials)
        
        // Vẽ nền tròn
        val paint = Paint().apply {
            isAntiAlias = true
            color = backgroundColor
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
        
        // Vẽ chữ cái đầu
        val textPaint = Paint().apply {
            isAntiAlias = true
            color = Color.WHITE
            textSize = size * 0.4f // 40% của kích thước avatar
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        
        val textBounds = Rect()
        textPaint.getTextBounds(initials, 0, initials.length, textBounds)
        val textY = size / 2f + textBounds.height() / 2f
        
        canvas.drawText(initials, size / 2f, textY, textPaint)
        
        return bitmap
    }
    
    /**
     * Lấy kích thước thực của ImageView theo pixels
     */
    private fun getImageViewSizeInPixels(imageView: ImageView): Int {
        return try {
            // Lấy kích thước từ layout params
            val layoutParams = imageView.layoutParams
            if (layoutParams != null) {
                val sizeInDp = maxOf(layoutParams.width, layoutParams.height)
                if (sizeInDp > 0) {
                    // Chuyển đổi từ dp sang pixels
                    TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        sizeInDp.toFloat(),
                        context.resources.displayMetrics
                    ).toInt()
                } else {
                    // Fallback: sử dụng kích thước mặc định
                    getDefaultAvatarSize()
                }
            } else {
                getDefaultAvatarSize()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting ImageView size", e)
            getDefaultAvatarSize()
        }
    }
    
    /**
     * Lấy kích thước mặc định cho avatar
     */
    private fun getDefaultAvatarSize(): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            48f, // 48dp mặc định
            context.resources.displayMetrics
        ).toInt()
    }
    
    /**
     * Lấy màu nền dựa trên initials
     */
    private fun getBackgroundColor(initials: String): Int {
        val colorIndex = initials.hashCode() % AVATAR_COLORS.size
        return if (colorIndex < 0) AVATAR_COLORS[-colorIndex] else AVATAR_COLORS[colorIndex]
    }
    
    /**
     * Load ảnh contact từ URI
     */
    private fun loadContactPhoto(imageView: ImageView, photoUri: String) {
        try {
            // Sử dụng Glide để load ảnh với xử lý tự động scale và crop
            Glide.with(context)
                .load(android.net.Uri.parse(photoUri))
                .apply(
                    RequestOptions()
                        .centerCrop() // Tự động scale và crop ảnh để vừa với ImageView
                        .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
                        .error(com.example.mycall.R.drawable.ic_person) // Fallback nếu lỗi
                        .placeholder(com.example.mycall.R.drawable.ic_person) // Placeholder khi đang load
                )
                .into(imageView)
            Log.d(TAG, "Loading contact photo from URI: $photoUri")
        } catch (e: Exception) {
            Log.e(TAG, "Error loading contact photo: ${e.message}")
            // Fallback về avatar mặc định
            imageView.setImageResource(com.example.mycall.R.drawable.ic_person)
        }
    }
    
    /**
     * Tạo avatar với kích thước tùy chỉnh
     */
    fun createCustomSizeAvatar(initials: String, sizeInDp: Int): Bitmap {
        val size = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            sizeInDp.toFloat(),
            context.resources.displayMetrics
        ).toInt()
        
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        
        // Màu nền
        val backgroundColor = getBackgroundColor(initials)
        
        // Vẽ nền tròn
        val paint = Paint().apply {
            isAntiAlias = true
            color = backgroundColor
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
        
        // Vẽ chữ cái đầu
        val textPaint = Paint().apply {
            isAntiAlias = true
            color = Color.WHITE
            textSize = size * 0.4f
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        
        val textBounds = Rect()
        textPaint.getTextBounds(initials, 0, initials.length, textBounds)
        val textY = size / 2f + textBounds.height() / 2f
        
        canvas.drawText(initials, size / 2f, textY, textPaint)
        
        return bitmap
    }
}
