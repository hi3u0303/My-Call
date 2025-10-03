package com.example.mycall.ui.blocking

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.mycall.R
import com.example.mycall.databinding.ActivityBlockedNumbersBinding

/**
 * Activity quản lý danh sách số bị chặn
 */
class BlockedNumbersActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityBlockedNumbersBinding
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBlockedNumbersBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupToolbar()
        showBlockedNumbersFragment()
    }
    
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Quản lý số bị chặn"
    }
    
    private fun showBlockedNumbersFragment() {
        val fragment = BlockedNumbersFragment()
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }
    
    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
