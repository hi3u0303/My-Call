package com.example.mycall

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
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
import com.example.mycall.utils.AnalyticsHelper
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var callOutgoingManager: CallOutgoingManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Bật hiển thị edge-to-edge
        WindowCompat.setDecorFitsSystemWindows(window, false)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Khởi tạo CallOutgoingManager
        callOutgoingManager = CallOutgoingManager(this)

        val navView: BottomNavigationView = binding.navView

        val navController = findNavController(R.id.nav_host_fragment_activity_main)
        
        // Cấu hình BottomNavigationView để hiển thị cả biểu tượng và nhãn văn bản
        navView.labelVisibilityMode = BottomNavigationView.LABEL_VISIBILITY_LABELED
        
        // Áp dụng bộ chọn màu cho nhãn văn bản
        navView.itemTextColor = getColorStateList(R.color.bottom_nav_text_color)
        
        // Áp dụng bộ chọn màu cho biểu tượng
        navView.itemIconTintList = getColorStateList(R.color.bottom_nav_icon_color)
        
        // Loại bỏ hiệu ứng ripple trong khi giữ bộ chọn màu và biểu tượng
        navView.itemRippleColor = null
        
        // Thiết lập điều hướng không có ActionBar
        navView.setupWithNavController(navController)
        
        // Track tab selection
        navView.setOnItemSelectedListener { item ->
            val tabName = when (item.itemId) {
                R.id.navigation_contacts -> "contacts"
                R.id.navigation_recents -> "recents"
                R.id.navigation_keypad -> "keypad"
                R.id.navigation_favorites -> "favorites"
                R.id.navigation_setting -> "settings"
                else -> "unknown"
            }
            AnalyticsHelper.logTabSelected(tabName)
            navController.navigate(item.itemId)
            true
        }

        // Thiết lập xử lý system window insets
        setupSystemWindowInsets()

        // Xử lý intent từ hệ thống khi ứng dụng được gọi làm dialer
        handleIncomingIntent(intent)
        
        // Xử lý navigation intent nếu có
        val navigateTo = intent.getStringExtra("navigate_to")
        if (navigateTo == "contacts") {
            navigateToContactsFragment()
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        intent?.let { handleIncomingIntent(it) }
    }

    private fun handleIncomingIntent(intent: Intent) {
        // Kiểm tra xem có cần navigate đến fragment cụ thể không
        val navigateTo = intent.getStringExtra("navigate_to")
        if (navigateTo == "contacts") {
            navigateToContactsFragment()
            return
        }
        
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
        if (!callOutgoingManager.canMakeCall(phoneNumber)) {
            val error = callOutgoingManager.getCallError(phoneNumber)
            Toast.makeText(this, "Không thể thực hiện cuộc gọi: $error", Toast.LENGTH_LONG).show()
            return
        }
        
        // Thực hiện cuộc gọi
        val success = callOutgoingManager.makeOutgoingCall(phoneNumber)
        if (success) {
            Toast.makeText(this, "Đang gọi $phoneNumber...", Toast.LENGTH_SHORT).show()
            // Refresh RecentsFragment nếu có để cập nhật danh sách cuộc gọi
            refreshRecentsFragmentIfNeeded()
        } else {
            Toast.makeText(this, "Không thể thực hiện cuộc gọi", Toast.LENGTH_SHORT).show()
        }
    }
    
    /**
     * Refresh RecentsFragment nếu nó đang được hiển thị
     */
    fun refreshRecentsFragmentIfNeeded() {
        try {
            val navController = findNavController(R.id.nav_host_fragment_activity_main)
            val currentDestination = navController.currentDestination
            if (currentDestination?.id == R.id.navigation_recents) {
                // Nếu đang ở RecentsFragment, refresh nó
                val fragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment_activity_main)
                if (fragment is androidx.fragment.app.Fragment) {
                    val recentsFragment = fragment.childFragmentManager.fragments.find { 
                        it is com.example.mycall.ui.recents.RecentsFragment 
                    } as? com.example.mycall.ui.recents.RecentsFragment
                    recentsFragment?.refreshCallLogsFromExternal()
                }
            }
        } catch (e: Exception) {
            // Ignore errors - không quan trọng nếu không thể refresh
            android.util.Log.d("MainActivity", "Could not refresh RecentsFragment", e)
        }
    }

    private fun navigateToKeypadWithNumber(phoneNumber: String) {
        val navController = findNavController(R.id.nav_host_fragment_activity_main)
        val bundle = Bundle().apply {
            putString("phone_number", phoneNumber)
        }
        navController.navigate(R.id.navigation_keypad, bundle)
    }
    
    /**
     * Navigate to ContactsFragment
     */
    private fun navigateToContactsFragment() {
        try {
            val navController = findNavController(R.id.nav_host_fragment_activity_main)
            navController.navigate(R.id.navigation_contacts)
            Log.d("MainActivity", "Navigated to ContactsFragment")
        } catch (e: Exception) {
            Log.e("MainActivity", "Error navigating to ContactsFragment", e)
        }
    }

    private fun setupSystemWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, windowInsets ->
            val systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            val navigationBars = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars())
            
            // Áp dụng padding cho container chính (loại trừ bottom cho navigation)
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            
            // Áp dụng bottom padding cho bottom navigation xem xét system navigation bar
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