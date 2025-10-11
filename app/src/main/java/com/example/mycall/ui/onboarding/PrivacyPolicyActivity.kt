package com.example.mycall.ui.onboarding

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import com.example.mycall.MainActivity
import com.example.mycall.databinding.ActivityPrivacyPolicyBinding

class PrivacyPolicyActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPrivacyPolicyBinding
    private lateinit var sharedPreferences: SharedPreferences
    private val PREFS_NAME = "MyCallPrefs"
    private val KEY_PRIVACY_ACCEPTED = "privacy_accepted"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Enable edge-to-edge display
        WindowCompat.setDecorFitsSystemWindows(window, false)
        
        binding = ActivityPrivacyPolicyBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        // Sử dụng device protected storage để tương thích với Android 15
        val deviceContext = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            createDeviceProtectedStorageContext()
        } else {
            this
        }
        sharedPreferences = deviceContext.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        
        setupListeners()
    }

    private fun setupListeners() {
        // Checkbox listener - enable/disable Continue button
        binding.checkboxAgree.setOnCheckedChangeListener { _, isChecked ->
            binding.btnContinue.isEnabled = isChecked
        }
        
        // Continue button listener
        binding.btnContinue.setOnClickListener {
            if (binding.checkboxAgree.isChecked) {
                savePrivacyAcceptance()
                navigateToMainActivity()
            }
        }
    }

    private fun savePrivacyAcceptance() {
        // Save privacy policy acceptance status
        sharedPreferences.edit()
            .putBoolean(KEY_PRIVACY_ACCEPTED, true)
            .apply()
    }

    private fun navigateToMainActivity() {
        // Navigate to MainActivity
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }

    companion object {
        fun isPrivacyAccepted(context: Context): Boolean {
            // Sử dụng device protected storage để tương thích với Android 15
            val deviceContext = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                context.createDeviceProtectedStorageContext()
            } else {
                context
            }
            val prefs = deviceContext.getSharedPreferences("MyCallPrefs", Context.MODE_PRIVATE)
            return prefs.getBoolean("privacy_accepted", false)
        }
        
        fun resetPrivacyAcceptance(context: Context) {
            // Sử dụng device protected storage để tương thích với Android 15
            val deviceContext = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                context.createDeviceProtectedStorageContext()
            } else {
                context
            }
            val prefs = deviceContext.getSharedPreferences("MyCallPrefs", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("privacy_accepted", false).apply()
        }
    }

    // Prevent back button press
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Do nothing - user must accept or close app
    }
}

