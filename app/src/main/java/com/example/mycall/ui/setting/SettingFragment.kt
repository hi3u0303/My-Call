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
import com.example.mycall.ui.wallpaper.WallpaperSelectionActivity
import com.example.mycall.utils.SoundManager
import com.example.mycall.fake.FakeCallActivity

class SettingFragment : Fragment() {

    private var _binding: FragmentSettingBinding? = null
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var soundManager: SoundManager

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
        
        // Khởi tạo SharedPreferences và SoundManager
        sharedPreferences = requireContext().getSharedPreferences("app_settings", 0)
        soundManager = SoundManager.getInstance(requireContext())
        
        setupClickListeners()
        loadSettings()
        
        return root
    }
    
    private fun setupClickListeners() {
        // Click card để hiển thị người gọi bị chặn
        binding.cardBlockCallers.setOnClickListener {
            soundManager.playKeyClickSound()
            openBlockedNumbersActivity()
        }
        
        // Wallpaper card
        binding.cardWallpaper.setOnClickListener {
            soundManager.playKeyClickSound()
            showWallpaperOptions()
        }
        
        // Theme card
        binding.cardTheme.setOnClickListener {
            soundManager.playKeyClickSound()
            showThemeOptions()
        }
        
        // Keyboard Sound và Vibrate switches được setup trong loadSettings()
        
        // Language card
        binding.cardLanguage.setOnClickListener {
            soundManager.playKeyClickSound()
            showLanguageOptions()
        }
        
        // Fake Call card
        binding.cardFakeCall.setOnClickListener {
            soundManager.playKeyClickSound()
            showFakeCallOptions()
        }
    }
    
    private fun loadSettings() {
        // Load keyboard sound setting
        val keyboardSoundEnabled = sharedPreferences.getBoolean("keyboard_sound", true)
        binding.switchKeyboardSound.setOnCheckedChangeListener(null) // Tạm thời disable listener
        binding.switchKeyboardSound.isChecked = keyboardSoundEnabled
        binding.switchKeyboardSound.setOnCheckedChangeListener { _, isChecked ->
            // Phát âm thanh click khi bật/tắt switch
            soundManager.playKeyClickSound()
            saveKeyboardSoundSetting(isChecked)
        }
        
        // Load keyboard vibrate setting
        val keyboardVibrateEnabled = sharedPreferences.getBoolean("keyboard_vibrate", true)
        binding.switchKeyboardVibrate.setOnCheckedChangeListener(null) // Tạm thời disable listener
        binding.switchKeyboardVibrate.isChecked = keyboardVibrateEnabled
        binding.switchKeyboardVibrate.setOnCheckedChangeListener { _, isChecked ->
            // Phát âm thanh click khi bật/tắt switch
            soundManager.playKeyClickSound()
            saveKeyboardVibrateSetting(isChecked)
        }
    }
    
    private fun openBlockedNumbersActivity() {
        val intent = Intent(requireContext(), BlockedNumbersActivity::class.java)
        startActivity(intent)
    }
    
    private fun showWallpaperOptions() {
        val intent = Intent(requireContext(), WallpaperSelectionActivity::class.java)
        startActivity(intent)
    }
    
    private fun showThemeOptions() {
        Toast.makeText(requireContext(), "Theme feature is under development", Toast.LENGTH_SHORT).show()
        // TODO: Implement theme selection
    }
    
    private fun saveKeyboardSoundSetting(enabled: Boolean) {
        sharedPreferences.edit().putBoolean("keyboard_sound", enabled).apply()
        android.util.Log.d("SettingFragment", "Keyboard sound setting saved: $enabled")
        Toast.makeText(requireContext(), 
            if (enabled) "Keyboard sound enabled" else "Keyboard sound disabled", 
            Toast.LENGTH_SHORT).show()
    }
    
    private fun saveKeyboardVibrateSetting(enabled: Boolean) {
        sharedPreferences.edit().putBoolean("keyboard_vibrate", enabled).apply()
        Toast.makeText(requireContext(), 
            if (enabled) "Keyboard vibration enabled" else "Keyboard vibration disabled", 
            Toast.LENGTH_SHORT).show()
    }
    
    private fun showLanguageOptions() {
        Toast.makeText(requireContext(), "Language feature is under development", Toast.LENGTH_SHORT).show()
        // TODO: Implement language selection
    }
    
    private fun showFakeCallOptions() {
        // Mở FakeCallActivity
        val intent = Intent(requireContext(), FakeCallActivity::class.java)
        startActivity(intent)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
