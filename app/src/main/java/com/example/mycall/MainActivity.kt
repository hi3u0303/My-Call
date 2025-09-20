package com.example.mycall

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.findNavController
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import com.example.mycall.databinding.ActivityMainBinding
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navView: BottomNavigationView = binding.navView

        val navController = findNavController(R.id.nav_host_fragment_activity_main)
        
        // Passing each menu ID as a set of Ids because each
        // menu should be considered as top level destinations.
        val appBarConfiguration = AppBarConfiguration(
            setOf(
                R.id.navigation_favorites, R.id.navigation_recents, R.id.navigation_contacts, R.id.navigation_keypad, R.id.navigation_setting
            )
        )
        setupActionBarWithNavController(navController, appBarConfiguration)
        navView.setupWithNavController(navController)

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
                    Toast.makeText(this, "Gọi số: $phoneNumber", Toast.LENGTH_SHORT).show()
                    // Điều hướng đến màn hình keypad với số điện thoại
                    navigateToKeypadWithNumber(phoneNumber)
                }
            }
        }
    }

    private fun navigateToKeypadWithNumber(phoneNumber: String) {
        val navController = findNavController(R.id.nav_host_fragment_activity_main)
        val bundle = Bundle().apply {
            putString("phone_number", phoneNumber)
        }
        navController.navigate(R.id.navigation_keypad, bundle)
    }
}