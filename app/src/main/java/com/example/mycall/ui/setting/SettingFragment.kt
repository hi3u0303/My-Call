package com.example.mycall.ui.setting

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.mycall.databinding.FragmentSettingBinding
import com.example.mycall.ui.blocking.BlockedNumbersActivity

class SettingFragment : Fragment() {

    private var _binding: FragmentSettingBinding? = null
    private lateinit var sharedPreferences: SharedPreferences

    // Thuộc tính này chỉ hợp lệ giữa onCreateView và
    // onDestroyView.
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val settingViewModel =
            ViewModelProvider(this).get(SettingViewModel::class.java)

        _binding = FragmentSettingBinding.inflate(inflater, container, false)
        val root: View = binding.root

        val textView: TextView = binding.textSetting
        settingViewModel.text.observe(viewLifecycleOwner) {
            textView.text = it
        }
        
        // Khởi tạo SharedPreferences
        sharedPreferences = requireContext().getSharedPreferences("app_settings", 0)
        
        setupClickListeners()
        loadSettings()
        
        return root
    }
    
    private fun setupClickListeners() {
        // Click card để hiển thị người gọi bị chặn
        binding.cardBlockCallers.setOnClickListener {
            openBlockedNumbersActivity()
        }
        
        // Wallpaper card
        binding.cardWallpaper.setOnClickListener {
            showWallpaperOptions()
        }
        
        // Theme card
        binding.cardTheme.setOnClickListener {
            showThemeOptions()
        }
        
        // Keyboard Sound switch
        binding.switchKeyboardSound.setOnCheckedChangeListener { _, isChecked ->
            saveKeyboardSoundSetting(isChecked)
        }
        
        // Keyboard Vibrate switch
        binding.switchKeyboardVibrate.setOnCheckedChangeListener { _, isChecked ->
            saveKeyboardVibrateSetting(isChecked)
        }
        
        // Language card
        binding.cardLanguage.setOnClickListener {
            showLanguageOptions()
        }
        
        // Fake Call card
        binding.cardFakeCall.setOnClickListener {
            showFakeCallOptions()
        }
    }
    
    private fun loadSettings() {
        // Load keyboard sound setting
        val keyboardSoundEnabled = sharedPreferences.getBoolean("keyboard_sound", true)
        binding.switchKeyboardSound.isChecked = keyboardSoundEnabled
        
        // Load keyboard vibrate setting
        val keyboardVibrateEnabled = sharedPreferences.getBoolean("keyboard_vibrate", true)
        binding.switchKeyboardVibrate.isChecked = keyboardVibrateEnabled
    }
    
    private fun openBlockedNumbersActivity() {
        val intent = Intent(requireContext(), BlockedNumbersActivity::class.java)
        startActivity(intent)
    }
    
    private fun showWallpaperOptions() {
        Toast.makeText(requireContext(), "Chức năng Wallpaper đang được phát triển", Toast.LENGTH_SHORT).show()
        // TODO: Implement wallpaper selection
    }
    
    private fun showThemeOptions() {
        Toast.makeText(requireContext(), "Chức năng Theme đang được phát triển", Toast.LENGTH_SHORT).show()
        // TODO: Implement theme selection
    }
    
    private fun saveKeyboardSoundSetting(enabled: Boolean) {
        sharedPreferences.edit().putBoolean("keyboard_sound", enabled).apply()
        Toast.makeText(requireContext(), 
            if (enabled) "Đã bật âm thanh bàn phím" else "Đã tắt âm thanh bàn phím", 
            Toast.LENGTH_SHORT).show()
    }
    
    private fun saveKeyboardVibrateSetting(enabled: Boolean) {
        sharedPreferences.edit().putBoolean("keyboard_vibrate", enabled).apply()
        Toast.makeText(requireContext(), 
            if (enabled) "Đã bật rung bàn phím" else "Đã tắt rung bàn phím", 
            Toast.LENGTH_SHORT).show()
    }
    
    private fun showLanguageOptions() {
        Toast.makeText(requireContext(), "Chức năng Language đang được phát triển", Toast.LENGTH_SHORT).show()
        // TODO: Implement language selection
    }
    
    private fun showFakeCallOptions() {
        Toast.makeText(requireContext(), "Chức năng Fake Call đang được phát triển", Toast.LENGTH_SHORT).show()
        // TODO: Implement fake call functionality
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
