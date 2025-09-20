package com.example.mycall.ui.permission

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.mycall.MainActivity
import com.example.mycall.R
import com.example.mycall.databinding.ActivityPermissionBinding
import com.example.mycall.debug.DefaultDialerDebugger
import com.example.mycall.debug.DefaultDialerComprehensiveDebugger
import com.example.mycall.ui.permission.PermissionHelper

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
            val errorInfo = DefaultDialerDebugger.getDetailedErrorInfo(this)
            Toast.makeText(this, "Không thể đặt làm dialer mặc định.\n$errorInfo", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        binding = ActivityPermissionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Khởi tạo SharedPreferences
        sharedPreferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        setupClickListeners()
        checkPermissionsAndDefaultDialer()
        
        // Debug thông tin default dialer
        DefaultDialerDebugger.debugDefaultDialerStatus(this)
        
        // Comprehensive debug
        val debugReport = DefaultDialerComprehensiveDebugger.comprehensiveDebug(this)
        Log.d("PermissionActivity", "Comprehensive Debug Report:\n$debugReport")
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

    private fun checkPermissionsAndDefaultDialer() {
        // Kiểm tra permissions trước
        if (!PermissionHelper.hasAllRequiredPermissions(this)) {
            Toast.makeText(this, "Cần cấp quyền để sử dụng ứng dụng", Toast.LENGTH_SHORT).show()
            PermissionHelper.requestRequiredPermissions(this, REQUEST_PERMISSIONS_CODE)
            return
        }
        
        // Kiểm tra notification permission
        if (!PermissionHelper.hasNotificationPermission(this)) {
            PermissionHelper.requestNotificationPermissions(this, REQUEST_NOTIFICATION_PERMISSIONS_CODE)
            return
        }
        
        // Kiểm tra default dialer status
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

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        when (requestCode) {
            REQUEST_PERMISSIONS_CODE -> {
                if (PermissionHelper.isPermissionGranted(grantResults)) {
                    Toast.makeText(this, "Đã cấp quyền thành công!", Toast.LENGTH_SHORT).show()
                    // Tiếp tục kiểm tra default dialer
                    checkPermissionsAndDefaultDialer()
                } else {
                    val errorInfo = PermissionHelper.getPermissionErrorInfo(this)
                    Toast.makeText(this, "Cần cấp quyền để sử dụng ứng dụng:\n$errorInfo", Toast.LENGTH_LONG).show()
                }
            }
            REQUEST_NOTIFICATION_PERMISSIONS_CODE -> {
                if (PermissionHelper.isPermissionGranted(grantResults)) {
                    Toast.makeText(this, "Đã cấp quyền thông báo!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Không có quyền thông báo, một số tính năng có thể không hoạt động", Toast.LENGTH_LONG).show()
                }
                // Tiếp tục kiểm tra default dialer
                checkPermissionsAndDefaultDialer()
            }
        }
    }

    companion object {
        private const val REQUEST_PERMISSIONS_CODE = 1001
        private const val REQUEST_NOTIFICATION_PERMISSIONS_CODE = 1002
        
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
