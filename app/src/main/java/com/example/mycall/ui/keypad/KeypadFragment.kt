package com.example.mycall.ui.keypad

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.mycall.databinding.FragmentKeypadBinding

class KeypadFragment : Fragment() {

    private var _binding: FragmentKeypadBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var phoneNumberTextView: TextView
    private var phoneNumber = ""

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
        
        setupKeypadButtons()
        setupActionButtons()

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
                makeCall(phoneNumber)
            }
        }

        binding.btnDelete.setOnClickListener {
            deleteLastDigit()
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

    private fun makeCall(phoneNumber: String) {
        val intent = Intent(Intent.ACTION_CALL)
        intent.data = Uri.parse("tel:$phoneNumber")
        startActivity(intent)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
