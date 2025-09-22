package com.example.mycall.ui.dialer

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.telecom.TelecomManager
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.example.mycall.MainActivity
import com.example.mycall.R
import com.example.mycall.databinding.ActivityDialerBinding
import com.example.mycall.ui.permission.PermissionHelper

/**
 * Activity xử lý các intent dialer để có thể được chọn làm dialer mặc định
 */
class DialerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDialerBinding
    private var phoneNumber: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        binding = ActivityDialerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Xử lý intent
        handleIntent(intent)
        
        setupClickListeners()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        intent?.let { handleIntent(it) }
    }

    private fun handleIntent(intent: Intent) {
        Log.d("DialerActivity", "Handling intent: ${intent.action}")
        Log.d("DialerActivity", "Intent data: ${intent.data}")
        
        when (intent.action) {
            Intent.ACTION_DIAL, Intent.ACTION_VIEW -> {
                // Lấy số điện thoại từ intent
                val number = getPhoneNumberFromIntent(intent)
                Log.d("DialerActivity", "Phone number from intent: $number")
                
                if (number != null) {
                    phoneNumber = number
                    binding.tvPhoneNumber.text = phoneNumber
                }
            }
            Intent.ACTION_CALL -> {
                // Xử lý call trực tiếp
                val number = getPhoneNumberFromIntent(intent)
                if (number != null) {
                    phoneNumber = number
                    binding.tvPhoneNumber.text = phoneNumber
                    makeCall(phoneNumber)
                }
            }
        }
    }

    private fun getPhoneNumberFromIntent(intent: Intent): String? {
        val data = intent.data
        return when {
            data != null && data.scheme == "tel" -> {
                data.schemeSpecificPart
            }
            intent.hasExtra(Intent.EXTRA_PHONE_NUMBER) -> {
                intent.getStringExtra(Intent.EXTRA_PHONE_NUMBER)
            }
            else -> null
        }
    }

    private fun setupClickListeners() {
        // Dialpad buttons
        binding.btn1.setOnClickListener { addDigit("1") }
        binding.btn2.setOnClickListener { addDigit("2") }
        binding.btn3.setOnClickListener { addDigit("3") }
        binding.btn4.setOnClickListener { addDigit("4") }
        binding.btn5.setOnClickListener { addDigit("5") }
        binding.btn6.setOnClickListener { addDigit("6") }
        binding.btn7.setOnClickListener { addDigit("7") }
        binding.btn8.setOnClickListener { addDigit("8") }
        binding.btn9.setOnClickListener { addDigit("9") }
        binding.btn0.setOnClickListener { addDigit("0") }
        binding.btnStar.setOnClickListener { addDigit("*") }
        binding.btnHash.setOnClickListener { addDigit("#") }

        // Call button
        binding.btnCall.setOnClickListener {
            if (phoneNumber.isNotEmpty()) {
                makeCall(phoneNumber)
            } else {
                Toast.makeText(this, "Vui lòng nhập số điện thoại", Toast.LENGTH_SHORT).show()
            }
        }

        // Delete button
        binding.btnDelete.setOnClickListener {
            if (phoneNumber.isNotEmpty()) {
                phoneNumber = phoneNumber.dropLast(1)
                binding.tvPhoneNumber.text = phoneNumber
            }
        }

        // Add contact button
        binding.btnAddContact.setOnClickListener {
            if (phoneNumber.isNotEmpty()) {
                addToContacts(phoneNumber)
            } else {
                Toast.makeText(this, "Vui lòng nhập số điện thoại", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun addDigit(digit: String) {
        phoneNumber += digit
        binding.tvPhoneNumber.text = phoneNumber
    }

    private fun makeCall(phoneNumber: String) {
        Log.d("DialerActivity", "=== MAKING CALL TO: $phoneNumber ===")
        
        // Kiểm tra quyền CALL_PHONE
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            Log.w("DialerActivity", "Missing CALL_PHONE permission")
            Toast.makeText(this, "Cần quyền gọi điện để thực hiện cuộc gọi", Toast.LENGTH_SHORT).show()
            PermissionHelper.requestRequiredPermissions(this, REQUEST_CALL_PERMISSION)
            return
        }

        try {
            Log.d("DialerActivity", "Creating call intent for: $phoneNumber")
            
            // Sử dụng hệ thống gọi điện - CallService sẽ tự động xử lý
            val callIntent = Intent(Intent.ACTION_CALL).apply {
                data = Uri.parse("tel:$phoneNumber")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            
            Log.d("DialerActivity", "Starting call intent")
            startActivity(callIntent)
            
            Log.d("DialerActivity", "Call intent started successfully")
        } catch (e: Exception) {
            Log.e("DialerActivity", "Error making call", e)
            Toast.makeText(this, "Không thể thực hiện cuộc gọi: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun addToContacts(phoneNumber: String) {
        try {
            val intent = Intent(Intent.ACTION_INSERT).apply {
                type = "vnd.android.cursor.dir/contact"
                putExtra("phone", phoneNumber)
            }
            startActivity(intent)
        } catch (e: Exception) {
            Log.e("DialerActivity", "Error adding to contacts", e)
            Toast.makeText(this, "Không thể thêm vào danh bạ: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        when (requestCode) {
            REQUEST_CALL_PERMISSION -> {
                if (PermissionHelper.isPermissionGranted(grantResults)) {
                    Toast.makeText(this, "Đã cấp quyền gọi điện!", Toast.LENGTH_SHORT).show()
                    // Thử gọi lại nếu có số điện thoại
                    if (phoneNumber.isNotEmpty()) {
                        makeCall(phoneNumber)
                    }
                } else {
                    Toast.makeText(this, "Cần quyền gọi điện để thực hiện cuộc gọi", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    companion object {
        private const val REQUEST_CALL_PERMISSION = 2001
    }
}
