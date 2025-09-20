package com.example.mycall.ui.permission

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.mycall.MainActivity
import com.example.mycall.R
import com.example.mycall.databinding.ActivityPermissionBinding

class PermissionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPermissionBinding
    private lateinit var sharedPreferences: SharedPreferences
    private val PREFS_NAME = "MyCallPrefs"
    private val KEY_PERMISSION_COMPLETED = "permission_completed"

    // Launcher để xử lý kết quả đặt làm dialer mặc định
    private val requestRoleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            Toast.makeText(this, "Ứng dụng đã được đặt làm dialer mặc định!", Toast.LENGTH_SHORT).show()
            // Lưu trạng thái đã hoàn thành và chuyển đến MainActivity
            savePermissionCompleted()
            navigateToMain()
        } else {
            Toast.makeText(this, "Không thể đặt làm dialer mặc định.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        binding = ActivityPermissionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Khởi tạo SharedPreferences
        sharedPreferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        setupClickListeners()
        checkDefaultDialerStatus()
    }

    private fun setupClickListeners() {
        binding.btnSetDefaultDialer.setOnClickListener {
            setAsDefaultDialer()
        }

        binding.tvSkipOption.setOnClickListener {
            // Lưu trạng thái đã hoàn thành và chuyển đến MainActivity
            savePermissionCompleted()
            navigateToMain()
        }
    }

    private fun checkDefaultDialerStatus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager.isRoleAvailable(RoleManager.ROLE_DIALER) && roleManager.isRoleHeld(RoleManager.ROLE_DIALER)) {
                // Đã là dialer mặc định, chuyển đến MainActivity
                savePermissionCompleted()
                navigateToMain()
            }
        }
    }

    private fun setAsDefaultDialer() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) {
                if (!roleManager.isRoleHeld(RoleManager.ROLE_DIALER)) {
                    val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
                    requestRoleLauncher.launch(intent)
                } else {
                    Toast.makeText(this, "Ứng dụng đã là dialer mặc định!", Toast.LENGTH_SHORT).show()
                    savePermissionCompleted()
                    navigateToMain()
                }
            }
        } else {
            // Cho Android cũ hơn, mở Settings để người dùng tự đặt
            val intent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
            startActivity(intent)
            Toast.makeText(this, "Vui lòng đặt ứng dụng làm dialer mặc định trong Settings.", Toast.LENGTH_LONG).show()
        }
    }

    private fun navigateToMain() {
        // Chuyển đến MainActivity
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish() // Đóng PermissionActivity
    }

    private fun savePermissionCompleted() {
        sharedPreferences.edit()
            .putBoolean(KEY_PERMISSION_COMPLETED, true)
            .apply()
    }

    companion object {
        fun isPermissionCompleted(context: Context): Boolean {
            val prefs = context.getSharedPreferences("MyCallPrefs", Context.MODE_PRIVATE)
            return prefs.getBoolean("permission_completed", false)
        }
        
        fun resetPermissionStatus(context: Context) {
            val prefs = context.getSharedPreferences("MyCallPrefs", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("permission_completed", false).apply()
        }
    }
}
