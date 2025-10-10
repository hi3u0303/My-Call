package com.example.mycall.ui.blocking

import android.app.Dialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import com.example.mycall.databinding.DialogAddNumberBinding
import com.example.mycall.utils.SoundManager

/**
 * Dialog thêm số vào danh sách chặn
 */
class AddNumberDialog(
    private val onNumberAdded: (String) -> Unit
) : DialogFragment() {
    
    private var _binding: DialogAddNumberBinding? = null
    private val binding get() = _binding!!
    private lateinit var soundManager: SoundManager
    
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogAddNumberBinding.inflate(layoutInflater)
        soundManager = SoundManager.getInstance(requireContext())
        
        setupViews()
        
        return AlertDialog.Builder(requireContext())
            .setTitle("Thêm số bị chặn")
            .setView(binding.root)
            .setPositiveButton("Thêm") { _, _ ->
                soundManager.playKeyClickSound()
                val phoneNumber = binding.etPhoneNumber.text.toString().trim()
                if (phoneNumber.isNotEmpty()) {
                    onNumberAdded(phoneNumber)
                } else {
                    Toast.makeText(requireContext(), "Vui lòng nhập số điện thoại", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Hủy") { _, _ ->
                soundManager.playKeyClickSound()
            }
            .create()
    }
    
    private fun setupViews() {
        binding.etPhoneNumber.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                // Phát âm thanh click khi người dùng gõ
                if (count > 0) {
                    soundManager.playKeyClickSound()
                }
            }
            override fun afterTextChanged(s: Editable?) {
                validatePhoneNumber(s.toString())
            }
        })
        
        binding.btnFromContacts.setOnClickListener {
            soundManager.playKeyClickSound()
            // TODO: Mở danh sách contacts để chọn
            Toast.makeText(requireContext(), "Chức năng chọn từ danh bạ sẽ được thêm sau", Toast.LENGTH_SHORT).show()
        }
        
        binding.btnFromCallLog.setOnClickListener {
            soundManager.playKeyClickSound()
            // TODO: Mở danh sách call log để chọn
            Toast.makeText(requireContext(), "Chức năng chọn từ lịch sử cuộc gọi sẽ được thêm sau", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun validatePhoneNumber(phoneNumber: String) {
        val isValid = phoneNumber.matches(Regex("^[+]?[0-9\\s\\-\\(\\)]{7,15}$"))
        binding.tilPhoneNumber.error = if (isValid || phoneNumber.isEmpty()) null else "Số điện thoại không hợp lệ"
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
