package com.example.mycall.ui.permission

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.telecom.TelecomManager
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresPermission
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.mycall.MainActivity
import com.example.mycall.R
import com.example.mycall.databinding.ActivityPermissionBinding
import com.example.mycall.debug.DefaultDialerDebugger
import com.example.mycall.debug.DefaultDialerComprehensiveDebugger
import com.example.mycall.debug.DefaultDialerStatusChecker
import com.example.mycall.ui.permission.PermissionHelper
import com.example.mycall.ui.onboarding.OnboardingActivity
import com.example.mycall.ui.onboarding.PrivacyPolicyActivity
import com.example.mycall.utils.NotificationHelper
import androidx.appcompat.app.AlertDialog

class PermissionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPermissionBinding
    private lateinit var sharedPreferences: SharedPreferences
    private val PREFS_NAME = "MyCallPrefs"
    private val KEY_PERMISSION_COMPLETED = "permission_completed"
    

    // Launcher để xử lý kết quả đặt làm dialer mặc định
    private val requestRoleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        Log.d("PermissionActivity", "Role request result: ${result.resultCode}")
        
        if (result.resultCode == RESULT_OK) {
            Log.d("PermissionActivity", "Successfully set as default dialer")
            // Lưu trạng thái đã hoàn thành và chuyển đến MainActivity
            savePermissionCompleted()
            navigateToMain()
        } else {
            Log.w("PermissionActivity", "Failed to set as default dialer, result code: ${result.resultCode}")
            
            // Kiểm tra lại trạng thái để đưa ra thông báo phù hợp
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = getSystemService(RoleManager::class.java)
                if (roleManager.isRoleHeld(RoleManager.ROLE_DIALER)) {
                    // Thực ra đã được set thành công
                    savePermissionCompleted()
                    navigateToMain()
                } else {
                    val errorInfo = DefaultDialerDebugger.getDetailedErrorInfo(this)
                    Toast.makeText(this, "Cannot set as default dialer.\n$errorInfo", Toast.LENGTH_SHORT).show()
                }
            } else {
                val errorInfo = DefaultDialerDebugger.getDetailedErrorInfo(this)
                Toast.makeText(this, "Cannot be set as default dialer.\n$errorInfo", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Enable edge-to-edge display
        WindowCompat.setDecorFitsSystemWindows(window, false)
        
        binding = ActivityPermissionBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        // Setup system window insets handling
        setupSystemWindowInsets()
        
        // Khởi tạo SharedPreferences với device protected storage để tương thích với Android 15
        val deviceContext = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            createDeviceProtectedStorageContext()
        } else {
            this
        }
        sharedPreferences = deviceContext.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)

        setupClickListeners()
        checkPermissionsAndDefaultDialer()
        
        // Debug thông tin default dialer (sẽ kiểm tra quyền bên trong)
        DefaultDialerDebugger.debugDefaultDialerStatus(this)
        
        // Comprehensive debug
        val debugReport = DefaultDialerComprehensiveDebugger.comprehensiveDebug(this)
        Log.d("PermissionActivity", "Comprehensive Debug Report:\n$debugReport")
        
        // Detailed status check
        DefaultDialerStatusChecker.logDetailedStatus(this)
        
        // Check notification settings
        checkNotificationSettings()
    }

    private fun setupClickListeners() {
        binding.btnSetDefaultDialer.setOnClickListener {
            setAsDefaultDialer()
        }
    }

    private fun checkPermissionsAndDefaultDialer() {
        Log.d("PermissionActivity", "=== CHECKING PERMISSIONS AND DEFAULT DIALER ===")
        
        // Kiểm tra permissions trước
        if (!PermissionHelper.hasAllRequiredPermissions(this)) {
            Log.d("PermissionActivity", "Missing required permissions")
            PermissionHelper.requestRequiredPermissions(this, REQUEST_PERMISSIONS_CODE)
            return
        }
        
        // Kiểm tra notification permission
        if (!PermissionHelper.hasNotificationPermission(this)) {
            Log.d("PermissionActivity", "Missing notification permission")
            PermissionHelper.requestNotificationPermissions(this, REQUEST_NOTIFICATION_PERMISSIONS_CODE)
            return
        }
        
        Log.d("PermissionActivity", "All permissions granted, checking default dialer status")
        
        // Kiểm tra default dialer status
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager.isRoleAvailable(RoleManager.ROLE_DIALER) && roleManager.isRoleHeld(RoleManager.ROLE_DIALER)) {
                Log.d("PermissionActivity", "Already default dialer, navigating to main")
                // Đã là dialer mặc định, chuyển đến MainActivity
                savePermissionCompleted()
                navigateToMain()
            }
        } else {
            // Kiểm tra cho Android cũ hơn
            if (checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
                try {
                    val telecomManager = getSystemService(Context.TELECOM_SERVICE) as TelecomManager
                    val currentDefault = telecomManager.defaultDialerPackage
                    val isCurrentlyDefault = currentDefault == packageName
                    
                    if (isCurrentlyDefault) {
                        Log.d("PermissionActivity", "Already default dialer on legacy Android")
                        savePermissionCompleted()
                        navigateToMain()
                    }
                } catch (e: Exception) {
                    Log.e("PermissionActivity", "Error checking default dialer on legacy Android", e)
                }
            }
        }
    }

    private fun setAsDefaultDialer() {
        Log.d("PermissionActivity", "=== ATTEMPTING TO SET AS DEFAULT DIALER ===")
        
        // Kiểm tra permissions trước
        if (!PermissionHelper.hasAllRequiredPermissions(this)) {
            val missingPermissions = PermissionHelper.getMissingPermissions(this)
            val errorMsg = "Lack of necessary rights:\n${missingPermissions.joinToString("\n")}"
            Toast.makeText(this, errorMsg, Toast.LENGTH_SHORT).show()
            PermissionHelper.requestRequiredPermissions(this, REQUEST_PERMISSIONS_CODE)
            return
        }
        
        // Kiểm tra notification permission
        if (!PermissionHelper.hasNotificationPermission(this)) {
            Toast.makeText(this, "Notification permission required to act as default dialer", Toast.LENGTH_SHORT).show()
            PermissionHelper.requestNotificationPermissions(this, REQUEST_NOTIFICATION_PERMISSIONS_CODE)
            return
        }
        
        // Kiểm tra chi tiết xem có thể set làm default dialer không
        if (!DefaultDialerStatusChecker.canBeSetAsDefaultDialer(this)) {
            val blockingIssues = DefaultDialerStatusChecker.getBlockingIssues(this)
            val errorMsg = "Cannot set as default dialer:\n${blockingIssues.joinToString("\n")}"
            Toast.makeText(this, errorMsg, Toast.LENGTH_SHORT).show()
            return
        }
        
        // Tất cả điều kiện đã đủ, có thể request default dialer
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) {
                if (!roleManager.isRoleHeld(RoleManager.ROLE_DIALER)) {
                    Log.d("PermissionActivity", "Requesting ROLE_DIALER")
                    val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
                    requestRoleLauncher.launch(intent)
                } else {
                    Log.d("PermissionActivity", "Already holds ROLE_DIALER")
                    savePermissionCompleted()
                    navigateToMain()
                }
            } else {
                Log.e("PermissionActivity", "ROLE_DIALER not available")
                Toast.makeText(this, "ROLE_DIALER is not available on this device", Toast.LENGTH_SHORT).show()
            }
        } else {
            // Cho Android cũ hơn, kiểm tra và hướng dẫn người dùng
            Log.d("PermissionActivity", "Using legacy Android method")
            handleLegacyAndroidDefaultDialer()
        }
    }

    private fun handleLegacyAndroidDefaultDialer() {
        // Kiểm tra xem có thể kiểm tra default dialer không
        if (checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
            try {
                val telecomManager = getSystemService(Context.TELECOM_SERVICE) as TelecomManager
                val currentDefault = telecomManager.defaultDialerPackage
                val isCurrentlyDefault = currentDefault == packageName
                
                if (isCurrentlyDefault) {
                    savePermissionCompleted()
                    navigateToMain()
                } else {
                    // Hướng dẫn người dùng đặt làm default dialer
                    showLegacyAndroidInstructions(currentDefault)
                }
            } catch (e: Exception) {
                Log.e("PermissionActivity", "Error checking default dialer on legacy Android", e)
                showLegacyAndroidInstructions(null)
            }
        } else {
            // Không có quyền, hướng dẫn chung
            showLegacyAndroidInstructions(null)
        }
    }
    
    private fun showLegacyAndroidInstructions(currentDefault: String?) {
        val message = if (currentDefault != null) {
            "The current application is the default dialer: $currentDefault\n\n" +
            "To set this app as your default dialer:\n" +
            "1. Enter Settings > Apps > Default apps\n" +
            "2. Select Phone app\n" +
            "3. Select ${getString(R.string.app_name)}"
        } else {
            "To set this app as your default dialer:\n" +
            "1. Enter Settings > Apps > Default apps\n" +
            "2. Select Phone app\n" +
            "3. Select ${getString(R.string.app_name)}"
        }
        
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        
        // Mở Settings sau 2 giây
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            try {
                val intent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
                startActivity(intent)
            } catch (e: Exception) {
                Log.e("PermissionActivity", "Cannot open default apps settings", e)
                // Fallback: mở Settings chung
                val fallbackIntent = Intent(Settings.ACTION_SETTINGS)
                startActivity(fallbackIntent)
            }
        }, 2000)
    }

    private fun navigateToMain() {
        // Luồng: Permission → Onboarding → Privacy Policy → MainActivity
        
        // Bước 1: Kiểm tra onboarding
        if (!OnboardingActivity.isOnboardingCompleted(this)) {
            // Chưa xem onboarding → đi đến OnboardingActivity
            val intent = Intent(this, OnboardingActivity::class.java)
            startActivity(intent)
            finish()
            return
        }
        
        // Bước 2: Kiểm tra privacy policy
        if (!PrivacyPolicyActivity.isPrivacyAccepted(this)) {
            // Đã xem onboarding nhưng chưa chấp nhận privacy → đi đến PrivacyPolicyActivity
            val intent = Intent(this, PrivacyPolicyActivity::class.java)
            startActivity(intent)
            finish()
            return
        }
        
        // Bước 3: Đã hoàn thành tất cả → đi đến MainActivity
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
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
                    // Tiếp tục kiểm tra default dialer
                    checkPermissionsAndDefaultDialer()
                } else {
                    val errorInfo = PermissionHelper.getPermissionErrorInfo(this)
                    Toast.makeText(this, "Permissions required to use the app:\n$errorInfo", Toast.LENGTH_SHORT).show()
                }
            }
            REQUEST_NOTIFICATION_PERMISSIONS_CODE -> {
                if (PermissionHelper.isPermissionGranted(grantResults)) {
                    // Permission granted, continue
                    checkPermissionsAndDefaultDialer()
                } else {
                    // Permission denied but continue anyway
                    checkPermissionsAndDefaultDialer()
                }
            }
        }
    }
    
    private fun setupSystemWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(insets.left, insets.top, insets.right, insets.bottom)
            windowInsets
        }
    }
    
    /**
     * Kiểm tra notification settings
     */
    private fun checkNotificationSettings() {
//        // Check if notifications are enabled
//        if (!NotificationHelper.areNotificationsEnabled(this)) {
//            Log.w("PermissionActivity", "Notifications are disabled")
//
//            AlertDialog.Builder(this)
//                .setTitle("Thông báo bị tắt")
//                .setTitle("Thông báo bị tắt")
//                .setMessage("Thông báo đã bị tắt cho ứng dụng này. Vui lòng bật để nhận thông báo cuộc gọi.")
//                .setPositiveButton("Cài đặt") { _, _ ->
//                    NotificationHelper.openNotificationSettings(this)
//                }
//                .setNegativeButton("Bỏ qua", null)
//                .show()
//            return
//        }
        
//        // Check notification channel (Android 8.0+)
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//            if (!NotificationHelper.isNotificationChannelEnabled(this, "call_background_channel")) {
//                Log.w("PermissionActivity", "Notification channel is disabled")
//
//                AlertDialog.Builder(this)
//                    .setTitle("Kênh thông báo bị tắt")
//                    .setMessage("Kênh thông báo cuộc gọi đã bị tắt. Vui lòng bật lại.")
//                    .setPositiveButton("Cài đặt") { _, _ ->
//                        NotificationHelper.openNotificationChannelSettings(this, "call_background_channel")
//                    }
//                    .setNegativeButton("Bỏ qua", null)
//                    .show()
//                return
//            }
//        }
        
        // Check full screen intent (Android 14+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (!NotificationHelper.canUseFullScreenIntent(this)) {
                Log.w("PermissionActivity", "Cannot use full screen intent")
                
                AlertDialog.Builder(this)
                    .setTitle("Full screen display permission")
                    .setMessage("To display incoming calls on the lock screen, please grant full screen display permission.")
                    .setPositiveButton("Setting") { _, _ ->
                        NotificationHelper.requestFullScreenIntentPermission(this)
                    }
                    .setNegativeButton("Skip", null)
                    .show()
                return
            }
        }
        
        Log.d("PermissionActivity", "✅ All notification settings are good")
    }

    companion object {
        private const val REQUEST_PERMISSIONS_CODE = 1001
        private const val REQUEST_NOTIFICATION_PERMISSIONS_CODE = 1002
        
        fun isPermissionCompleted(context: Context): Boolean {
            // Sử dụng device protected storage để tương thích với Android 15
            val deviceContext = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                context.createDeviceProtectedStorageContext()
            } else {
                context
            }
            val prefs = deviceContext.getSharedPreferences("MyCallPrefs", Context.MODE_PRIVATE)
            return prefs.getBoolean("permission_completed", false)
        }
        
        fun resetPermissionStatus(context: Context) {
            // Sử dụng device protected storage để tương thích với Android 15
            val deviceContext = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                context.createDeviceProtectedStorageContext()
            } else {
                context
            }
            val prefs = deviceContext.getSharedPreferences("MyCallPrefs", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("permission_completed", false).apply()
        }
    }
}

