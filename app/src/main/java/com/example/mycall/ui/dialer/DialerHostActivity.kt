package com.example.mycall.ui.dialer

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.mycall.ui.keypad.KeypadFragment

/**
 * Activity wrapper đơn giản để host KeypadFragment
 * Xử lý các intent dialer để có thể được chọn làm dialer mặc định
 */
class DialerHostActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Tạo và hiển thị KeypadFragment
        if (savedInstanceState == null) {
            val fragment = KeypadFragment()
            supportFragmentManager.beginTransaction()
                .replace(android.R.id.content, fragment)
                .commit()
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        // Forward intent đến fragment hiện tại
        val fragment = supportFragmentManager.findFragmentById(android.R.id.content)
        if (fragment is KeypadFragment) {
            // Fragment sẽ tự động xử lý intent mới trong handleIntentFromActivity()
            setIntent(intent)
        }
    }
}
