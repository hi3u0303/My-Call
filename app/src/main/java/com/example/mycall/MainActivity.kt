package com.example.mycall

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.findNavController
import androidx.navigation.ui.setupWithNavController
import com.example.mycall.call.CallOutgoingManager
import com.example.mycall.databinding.ActivityMainBinding
import com.example.mycall.utils.BottomNavigationUtils
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var callOutgoingManager: CallOutgoingManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Enable edge-to-edge display
        WindowCompat.setDecorFitsSystemWindows(window, false)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Khởi tạo CallOutgoingManager
        callOutgoingManager = CallOutgoingManager(this)

        val navView: BottomNavigationView = binding.navView

        val navController = findNavController(R.id.nav_host_fragment_activity_main)
        
        // Configure BottomNavigationView to show both icons and text labels
        navView.labelVisibilityMode = BottomNavigationView.LABEL_VISIBILITY_LABELED
        
        // Apply color selector for text labels
        navView.itemTextColor = getColorStateList(R.color.bottom_nav_text_color)
        
        // Apply color selector for icons
        navView.itemIconTintList = getColorStateList(R.color.bottom_nav_icon_color)
        
        // Remove ripple effect while keeping color and icon selectors
        navView.itemRippleColor = null
        
        // Setup navigation without ActionBar
        navView.setupWithNavController(navController)

        // Setup system window insets handling
        setupSystemWindowInsets()

        // Xử lý intent từ hệ thống khi ứng dụng được gọi làm dialer
        handleIncomingIntent(intent)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        intent?.let { handleIncomingIntent(it) }
    }

    private fun handleIncomingIntent(intent: Intent) {
        when (intent.action) {
            Intent.ACTION_CALL,
            Intent.ACTION_DIAL,
            Intent.ACTION_VIEW -> {
                val data = intent.data
                if (data != null && data.scheme == "tel") {
                    val phoneNumber = data.schemeSpecificPart
                    handlePhoneCall(phoneNumber)
                }
            }
        }
    }
    
    private fun handlePhoneCall(phoneNumber: String) {
        // Kiểm tra xem có thể thực hiện cuộc gọi không
        if (!callOutgoingManager.canMakeCall()) {
            val error = callOutgoingManager.getCallError()
            Toast.makeText(this, "Không thể thực hiện cuộc gọi: $error", Toast.LENGTH_LONG).show()
            return
        }
        
        // Thực hiện cuộc gọi
        val success = callOutgoingManager.makeOutgoingCall(phoneNumber)
        if (success) {
            Toast.makeText(this, "Đang gọi $phoneNumber...", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Không thể thực hiện cuộc gọi", Toast.LENGTH_SHORT).show()
        }
    }

    private fun navigateToKeypadWithNumber(phoneNumber: String) {
        val navController = findNavController(R.id.nav_host_fragment_activity_main)
        val bundle = Bundle().apply {
            putString("phone_number", phoneNumber)
        }
        navController.navigate(R.id.navigation_keypad, bundle)
    }

    private fun setupSystemWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, windowInsets ->
            val systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            val navigationBars = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars())
            
            // Apply padding to main container (excluding bottom for navigation)
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            
            // Apply bottom padding to bottom navigation considering system navigation bar
            val systemBottomInset = maxOf(systemBars.bottom, navigationBars.bottom)
            binding.navView.setPadding(
                binding.navView.paddingLeft,
                binding.navView.paddingTop,
                binding.navView.paddingRight,
                systemBottomInset
            )
            
            windowInsets
        }
    }
    
    /**
     * Get the bottom navigation view for fragments to use
     */
    fun getBottomNavigationView(): BottomNavigationView = binding.navView
}