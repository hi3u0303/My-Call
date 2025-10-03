package com.example.mycall.utils

import android.content.Context
import android.content.res.Resources
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.mycall.R
import com.google.android.material.bottomnavigation.BottomNavigationView

/**
 * Utility class for handling bottom navigation spacing and margins
 */
object BottomNavigationUtils {
    
    /**
     * Get the appropriate bottom margin for fragments based on screen size
     */
    fun getFragmentBottomMargin(context: Context): Int {
        return context.resources.getDimensionPixelSize(R.dimen.fragment_bottom_margin)
    }
    
    /**
     * Get the bottom navigation height from resources
     */
    fun getBottomNavHeight(context: Context): Int {
        return context.resources.getDimensionPixelSize(R.dimen.bottom_nav_height)
    }
    
    /**
     * Apply bottom margin to a view to avoid bottom navigation overlap
     */
    fun applyBottomMargin(view: View, context: Context) {
        val layoutParams = view.layoutParams as? ViewGroup.MarginLayoutParams
        layoutParams?.let {
            it.bottomMargin = getFragmentBottomMargin(context)
            view.layoutParams = it
        }
    }
    
    /**
     * Apply bottom margin with additional padding
     */
    fun applyBottomMarginWithPadding(view: View, context: Context) {
        val layoutParams = view.layoutParams as? ViewGroup.MarginLayoutParams
        layoutParams?.let {
            it.bottomMargin = context.resources.getDimensionPixelSize(R.dimen.fragment_bottom_margin_with_padding)
            view.layoutParams = it
        }
    }
    
    /**
     * Get actual bottom navigation height from view (runtime)
     */
    fun getActualBottomNavHeight(bottomNavView: BottomNavigationView?): Int {
        return bottomNavView?.let { nav ->
            val height = nav.height
            if (height > 0) {
                height
            } else {
                nav.measuredHeight.takeIf { it > 0 } ?: getDefaultBottomNavHeight(nav.context)
            }
        } ?: 0
    }
    
    /**
     * Get default bottom navigation height when unable to measure
     */
    private fun getDefaultBottomNavHeight(context: Context): Int {
        return getBottomNavHeight(context)
    }
    
    /**
     * Apply system window insets handling for bottom navigation
     */
    fun handleSystemWindowInsets(view: View, bottomNavView: BottomNavigationView?) {
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val navigationBars = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            val bottomNavHeight = getActualBottomNavHeight(bottomNavView)
            
            // Tính toán tổng khoảng cách bottom: system navigation bar + bottom navigation
            val totalBottomSpacing = maxOf(systemBars.bottom, navigationBars.bottom) + bottomNavHeight
            
            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                totalBottomSpacing
            )
            insets
        }
    }
    
    /**
     * Get total bottom spacing including system navigation bar and bottom navigation
     */
    fun getTotalBottomSpacing(context: Context, rootView: View): Int {
        val fragmentBottomMargin = getFragmentBottomMargin(context)
        val rootWindowInsets = ViewCompat.getRootWindowInsets(rootView)
        
        return if (rootWindowInsets != null) {
            val systemBars = rootWindowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            val navigationBars = rootWindowInsets.getInsets(WindowInsetsCompat.Type.navigationBars())
            
            // Sử dụng inset bottom lớn hơn của system bars hoặc navigation bars
            val systemBottomInset = maxOf(systemBars.bottom, navigationBars.bottom)
            fragmentBottomMargin + systemBottomInset
        } else {
            fragmentBottomMargin
        }
    }
    
    /**
     * Apply dynamic bottom margin that accounts for system navigation bar
     */
    fun applyDynamicBottomMargin(view: View, context: Context) {
        val totalSpacing = getTotalBottomSpacing(context, view)
        val layoutParams = view.layoutParams as? ViewGroup.MarginLayoutParams
        layoutParams?.let {
            it.bottomMargin = totalSpacing
            view.layoutParams = it
        }
    }
    
    /**
     * Convert dp to pixels
     */
    fun dpToPx(context: Context, dp: Float): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp,
            context.resources.displayMetrics
        ).toInt()
    }
    
    /**
     * Get screen width category for responsive design
     */
    fun getScreenWidthCategory(context: Context): ScreenWidthCategory {
        val screenWidthDp = context.resources.configuration.screenWidthDp
        return when {
            screenWidthDp < 360 -> ScreenWidthCategory.SMALL
            screenWidthDp < 480 -> ScreenWidthCategory.MEDIUM
            screenWidthDp < 600 -> ScreenWidthCategory.LARGE_MEDIUM
            else -> ScreenWidthCategory.LARGE
        }
    }
    
    enum class ScreenWidthCategory {
        SMALL,      // < 360dp
        MEDIUM,     // 360dp - 479dp
        LARGE_MEDIUM, // 480dp - 599dp
        LARGE       // >= 600dp
    }
}
