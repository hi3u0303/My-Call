package com.example.mycall.ui.onboarding

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.viewpager2.widget.ViewPager2
import com.example.mycall.MainActivity
import com.example.mycall.R
import com.example.mycall.databinding.ActivityOnboardingBinding
import com.example.mycall.utils.AnalyticsHelper

class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnboardingBinding
    private lateinit var sharedPreferences: SharedPreferences
    private val PREFS_NAME = "MyCallPrefs"
    private val KEY_ONBOARDING_COMPLETED = "onboarding_completed"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Enable edge-to-edge display
        WindowCompat.setDecorFitsSystemWindows(window, false)
        
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        // Sử dụng device protected storage để tương thích với Android 15
        val deviceContext = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            createDeviceProtectedStorageContext()
        } else {
            this
        }
        sharedPreferences = deviceContext.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        
        setupViewPager()
        setupIndicators(3)
        setCurrentIndicator(0)
        setupClickListeners()
        
        // Log onboarding started
        AnalyticsHelper.logOnboardingStarted()
    }

    private fun setupViewPager() {
        val adapter = OnboardingAdapter(this)
        binding.viewPager.adapter = adapter
        
        // Listen to page changes
        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                setCurrentIndicator(position)
                updateButtonsVisibility(position)
            }
        })
        
        // Initial button state
        updateButtonsVisibility(0)
    }

    private fun setupIndicators(count: Int) {
        val indicators = Array(count) { ImageView(this) }
        val size6dp = (6 * resources.displayMetrics.density).toInt()
        val indicatorLayout = binding.indicatorLayout

        for (i in indicators.indices) {
            indicators[i] = ImageView(this)
            indicators[i].setImageDrawable(
                ContextCompat.getDrawable(this, R.drawable.indicator_selector)
            )
            // Tạo layoutParams riêng cho mỗi indicator
            val layoutParams = LinearLayout.LayoutParams(size6dp, size6dp)
            layoutParams.setMargins(1, 0, 1, 0)
            indicators[i].layoutParams = layoutParams
            indicatorLayout.addView(indicators[i])
        }
    }

    private fun setCurrentIndicator(index: Int) {
        val indicatorLayout = binding.indicatorLayout
        val size6dp = (6 * resources.displayMetrics.density).toInt()
        val size24dp = (24 * resources.displayMetrics.density).toInt()
        
        for (i in 0 until indicatorLayout.childCount) {
            val imageView = indicatorLayout.getChildAt(i) as ImageView
            val isSelected = i == index
            
            // Set drawable trực tiếp thay vì dùng selector
            if (isSelected) {
                imageView.setImageDrawable(
                    ContextCompat.getDrawable(this, R.drawable.indicator_active)
                )
            } else {
                imageView.setImageDrawable(
                    ContextCompat.getDrawable(this, R.drawable.indicator_inactive)
                )
            }
            
            // Cập nhật width dựa trên trạng thái - tạo layoutParams mới
            val layoutParams = LinearLayout.LayoutParams(
                if (isSelected) size24dp else size6dp,
                size6dp
            )
            layoutParams.setMargins(1, 0, 1, 0)
            imageView.layoutParams = layoutParams
        }
    }

    private fun setupClickListeners() {
        binding.btnNext.setOnClickListener {
            val currentItem = binding.viewPager.currentItem
            if (currentItem < 2) {
                binding.viewPager.currentItem = currentItem + 1
            }
        }
        
        binding.btnBack.setOnClickListener {
            val currentItem = binding.viewPager.currentItem
            if (currentItem > 0) {
                binding.viewPager.currentItem = currentItem - 1
            }
        }
        
        binding.btnGetStarted.setOnClickListener {
            completeOnboarding()
        }
    }

    private fun updateButtonsVisibility(position: Int) {
        when (position) {
            0 -> {
                // First page - only Next button
                binding.btnBack.visibility = View.GONE
                binding.buttonContainer.visibility = View.VISIBLE
                binding.btnGetStarted.visibility = View.GONE
            }
            1 -> {
                // Second page - Back and Next buttons
                binding.btnBack.visibility = View.VISIBLE
                binding.buttonContainer.visibility = View.VISIBLE
                binding.btnGetStarted.visibility = View.GONE
            }
            2 -> {
                // Last page - only Get Started button
                binding.buttonContainer.visibility = View.GONE
                binding.btnGetStarted.visibility = View.VISIBLE
            }
        }
    }

    private fun completeOnboarding() {
        // Save onboarding completed status
        sharedPreferences.edit()
            .putBoolean(KEY_ONBOARDING_COMPLETED, true)
            .apply()
        
        // Log onboarding completed
        AnalyticsHelper.logOnboardingCompleted()
        
        // Navigate to PrivacyPolicyActivity
        val intent = Intent(this, PrivacyPolicyActivity::class.java)
        startActivity(intent)
        finish()
    }

    companion object {
        fun isOnboardingCompleted(context: Context): Boolean {
            // Sử dụng device protected storage để tương thích với Android 15
            val deviceContext = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                context.createDeviceProtectedStorageContext()
            } else {
                context
            }
            val prefs = deviceContext.getSharedPreferences("MyCallPrefs", Context.MODE_PRIVATE)
            return prefs.getBoolean("onboarding_completed", false)
        }
        
        fun resetOnboardingStatus(context: Context) {
            // Sử dụng device protected storage để tương thích với Android 15
            val deviceContext = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                context.createDeviceProtectedStorageContext()
            } else {
                context
            }
            val prefs = deviceContext.getSharedPreferences("MyCallPrefs", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("onboarding_completed", false).apply()
        }
    }
}

