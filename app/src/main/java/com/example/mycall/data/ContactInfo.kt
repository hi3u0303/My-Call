package com.example.mycall.data

import android.graphics.Bitmap

/**
 * Data class để lưu thông tin contact
 */
data class ContactInfo(
    val name: String?,
    val photoUri: String?,
    val photoBitmap: Bitmap?
)
