package com.example.mycall.ui.keypad

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.telecom.TelecomManager
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.mycall.R
import com.example.mycall.data.sim.SIMAccount
import com.example.mycall.data.sim.SIMHelper
import com.example.mycall.call.CallOutgoingManager
import com.example.mycall.databinding.FragmentKeypadBinding
import com.example.mycall.ui.contact.AddContactActivity
import com.example.mycall.ui.permission.PermissionHelper

class KeypadFragment : Fragment() {

    private var _binding: FragmentKeypadBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var phoneNumberTextView: TextView
    private lateinit var simHelper: SIMHelper
    private lateinit var callOutgoingManager: CallOutgoingManager
    private var phoneNumber = ""
    private var availableSIMs = listOf<SIMAccount>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val keypadViewModel =
            ViewModelProvider(this).get(KeypadViewModel::class.java)

        _binding = FragmentKeypadBinding.inflate(inflater, container, false)
        val root: View = binding.root

        phoneNumberTextView = binding.textPhoneNumber
        simHelper = SIMHelper(requireContext())
        callOutgoingManager = CallOutgoingManager(requireContext())
        
        setupKeypadButtons()
        setupActionButtons()
        loadSIMData()
        
        // Xử lý intent từ activity nếu có
        handleIntentFromActivity()

        return root
    }
    
    /**
     * Xử lý intent từ activity để có thể được chọn làm dialer mặc định
     */
    private fun handleIntentFromActivity() {
        val activity = requireActivity()
        val intent = activity.intent
        
        Log.d("KeypadFragment", "Handling intent: ${intent.action}")
        Log.d("KeypadFragment", "Intent data: ${intent.data}")
        
        when (intent.action) {
            Intent.ACTION_DIAL, Intent.ACTION_VIEW -> {
                // Lấy số điện thoại từ intent
                val number = getPhoneNumberFromIntent(intent)
                Log.d("KeypadFragment", "Phone number from intent: $number")
                
                if (number != null) {
                    phoneNumber = number
                    updatePhoneNumberDisplay()
                }
            }
            Intent.ACTION_CALL -> {
                // Xử lý call trực tiếp
                val number = getPhoneNumberFromIntent(intent)
                if (number != null) {
                    phoneNumber = number
                    updatePhoneNumberDisplay()
                    makeCallFromIntent(phoneNumber)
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
    
    private fun makeCallFromIntent(phoneNumber: String) {
        Log.d("KeypadFragment", "=== MAKING CALL FROM INTENT TO: $phoneNumber ===")
        
        // Kiểm tra quyền CALL_PHONE
        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            Log.w("KeypadFragment", "Missing CALL_PHONE permission")
            Toast.makeText(context, "Cần quyền gọi điện để thực hiện cuộc gọi", Toast.LENGTH_SHORT).show()
            PermissionHelper.requestRequiredPermissions(requireActivity(), REQUEST_CALL_PERMISSION)
            return
        }

        try {
            Log.d("KeypadFragment", "Creating call intent for: $phoneNumber")
            
            // Sử dụng hệ thống gọi điện - CallService sẽ tự động xử lý
            val callIntent = Intent(Intent.ACTION_CALL).apply {
                data = Uri.parse("tel:$phoneNumber")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            
            Log.d("KeypadFragment", "Starting call intent")
            startActivity(callIntent)
            
            Log.d("KeypadFragment", "Call intent started successfully")
        } catch (e: Exception) {
            Log.e("KeypadFragment", "Error making call", e)
            Toast.makeText(context, "Không thể thực hiện cuộc gọi: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupKeypadButtons() {
        val keypadButtons = listOf(
            binding.btn1 to "1",
            binding.btn2 to "2", 
            binding.btn3 to "3",
            binding.btn4 to "4",
            binding.btn5 to "5",
            binding.btn6 to "6",
            binding.btn7 to "7",
            binding.btn8 to "8",
            binding.btn9 to "9",
            binding.btnStar to "*",
            binding.btn0 to "0",
            binding.btnHash to "#"
        )

        keypadButtons.forEach { (frameLayout, digit) ->
            frameLayout.setOnClickListener {
                addDigit(digit)
            }
        }
    }

    private fun setupActionButtons() {
        binding.btnCall.setOnClickListener {
            if (phoneNumber.isNotEmpty()) {
                if (simHelper.isDualSIM()) {
                    showSIMSelectionDialog()
                } else {
                    makeCall(phoneNumber, simHelper.getDefaultSIMForCall())
                }
            }
        }

        binding.btnDelete.setOnClickListener {
            deleteLastDigit()
        }
        
        // Add Contact button
        binding.btnAddContact.setOnClickListener {
            openAddContactActivity()
        }
    }
    
    private fun loadSIMData() {
        if (checkPermissions()) {
            availableSIMs = simHelper.getAvailableSIMCards()
            updateCallButton()
        } else {
            requestPermissions()
        }
    }
    
    private fun updateCallButton() {
        if (simHelper.isDualSIM()) {
            // Hiển thị 2 nút gọi cho Dual SIM
            // Note: Cần tìm button bằng findViewById thay vì binding
            // TODO: Thêm nút gọi SIM 2
        } else {
            // Note: Cần tìm button bằng findViewById thay vì binding
        }
    }

    private fun addDigit(digit: String) {
        phoneNumber += digit
        updatePhoneNumberDisplay()
    }

    private fun deleteLastDigit() {
        if (phoneNumber.isNotEmpty()) {
            phoneNumber = phoneNumber.dropLast(1)
            updatePhoneNumberDisplay()
        }
    }

    private fun updatePhoneNumberDisplay() {
        phoneNumberTextView.text = phoneNumber
    }
    
    private fun showSIMSelectionDialog() {
        val dialog = SIMSelectionDialog(availableSIMs) { selectedSIM ->
            makeCall(phoneNumber, selectedSIM)
        }
        dialog.show(parentFragmentManager, "sim_selection")
    }

    private fun makeCall(phoneNumber: String, simAccount: SIMAccount) {
        // Kiểm tra có thể thực hiện cuộc gọi không
        if (!callOutgoingManager.canMakeCall()) {
            val error = callOutgoingManager.getCallError()
            Toast.makeText(context, error ?: "Không thể thực hiện cuộc gọi", Toast.LENGTH_LONG).show()
            return
        }
        
        // Thực hiện cuộc gọi đi
        val success = callOutgoingManager.makeOutgoingCall(
            phoneNumber = phoneNumber,
            callerDisplayName = null,
            simAccount = simAccount
        )
        
        if (!success) {
            Toast.makeText(context, "Không thể thực hiện cuộc gọi", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun checkPermissions(): Boolean {
        return ActivityCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    private fun checkCallPermission(): Boolean {
        return ActivityCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    private fun requestPermissions() {
        ActivityCompat.requestPermissions(
            requireActivity(),
            arrayOf(Manifest.permission.READ_PHONE_STATE),
            REQUEST_PERMISSIONS
        )
    }
    
    private fun requestCallPermission() {
        ActivityCompat.requestPermissions(
            requireActivity(),
            arrayOf(Manifest.permission.CALL_PHONE),
            REQUEST_CALL_PERMISSION
        )
    }
    
    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            REQUEST_PERMISSIONS -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    loadSIMData()
                } else {
                    Toast.makeText(context, "Cần quyền truy cập thông tin SIM", Toast.LENGTH_LONG).show()
                }
            }
            REQUEST_CALL_PERMISSION -> {
                if (PermissionHelper.isPermissionGranted(grantResults)) {
                    Toast.makeText(context, "Đã cấp quyền gọi điện!", Toast.LENGTH_SHORT).show()
                    // Thử gọi lại nếu có số điện thoại từ intent
                    if (phoneNumber.isNotEmpty()) {
                        makeCallFromIntent(phoneNumber)
                    }
                } else {
                    Toast.makeText(context, "Cần quyền gọi điện để thực hiện cuộc gọi", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
    
    private fun openAddContactActivity() {
        val intent = Intent(requireContext(), AddContactActivity::class.java)
        // Truyền số điện thoại hiện tại nếu có
        if (phoneNumber.isNotEmpty()) {
            intent.putExtra(AddContactActivity.EXTRA_PHONE_NUMBER, phoneNumber)
        }
        startActivityForResult(intent, REQUEST_ADD_CONTACT)
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_ADD_CONTACT && resultCode == android.app.Activity.RESULT_OK) {
            val contactSaved = data?.getBooleanExtra(AddContactActivity.EXTRA_CONTACT_SAVED, false) ?: false
            if (contactSaved) {
                val contactName = data?.getStringExtra(AddContactActivity.EXTRA_CONTACT_NAME) ?: ""
                Toast.makeText(context, "Đã lưu liên lạc: $contactName", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    companion object {
        private const val REQUEST_PERMISSIONS = 1001
        private const val REQUEST_CALL_PERMISSION = 1002
        private const val REQUEST_ADD_CONTACT = 1003
    }
}
