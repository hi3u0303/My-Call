package com.example.mycall.ui.wallpaper

import android.content.Context
import android.util.AttributeSet
import androidx.cardview.widget.CardView

/**
 * Custom CardView that maintains a 4:3 aspect ratio (width:height = 3:4)
 * Height will always be 4/3 of the width
 */
class AspectRatioCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : CardView(context, attrs, defStyleAttr) {

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        // Tính chiều cao để duy trì tỷ lệ khung hình 4:3 (chiều cao = chiều rộng * 4/3)
        val height = (width * 4 / 3).toInt()
        val newHeightMeasureSpec = MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY)
        super.onMeasure(widthMeasureSpec, newHeightMeasureSpec)
    }
}
