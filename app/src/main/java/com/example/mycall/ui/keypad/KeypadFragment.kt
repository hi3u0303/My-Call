package com.example.mycall.ui.keypad

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.telecom.TelecomManager
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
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

        return root
    }

    private fun setupKeypadButtons() {
        val buttons = listOf(
            binding.btn1, binding.btn2, binding.btn3,
            binding.btn4, binding.btn5, binding.btn6,
            binding.btn7, binding.btn8, binding.btn9,
            binding.btnStar, binding.btn0, binding.btnHash
        )

        buttons.forEach { button ->
            button.setOnClickListener { view ->
                val buttonText = (view as Button).text.toString()
                val digit = buttonText.split("\n")[0] // Get only the main digit/character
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
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    // Permission granted, user can make call now
                } else {
                    Toast.makeText(context, "Cần quyền gọi điện", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
    
    companion object {
        private const val REQUEST_PERMISSIONS = 1001
        private const val REQUEST_CALL_PERMISSION = 1002
    }
}
