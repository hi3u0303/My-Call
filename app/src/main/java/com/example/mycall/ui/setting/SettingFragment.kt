package com.example.mycall.ui.setting

import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.mycall.databinding.FragmentSettingBinding
import com.example.mycall.ui.blocking.BlockedNumbersActivity
import com.example.mycall.ui.wallpaper.WallpaperSelectionActivity
import com.example.mycall.utils.SoundManager
import com.example.mycall.fake.FakeCallActivity
import com.example.mycall.utils.NotificationHelper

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
        
        // Keyboard Sound và Vibrate switches được setup trong loadSettings()
        
        // Language card
        binding.cardLanguage.setOnClickListener {
            showLanguageOptions()
        }
        
        // Fake Call card
        binding.cardFakeCall.setOnClickListener {
            // Phát âm thanh click khi nhấn nút fake call
            soundManager.playKeyClickSound()
            showFakeCallOptions()
        }
        
        // Check Notifications card
        binding.cardCheckNotifications.setOnClickListener {
            soundManager.playKeyClickSound()
            checkNotificationSettingsFromSettings()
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
        // Phát âm thanh click khi nhấn nút fake call
        soundManager.playKeyClickSound()
        
        // Mở FakeCallActivity
        val intent = Intent(requireContext(), FakeCallActivity::class.java)
        startActivity(intent)
    }
    
    /**
     * Kiểm tra cài đặt thông báo và hiển thị kết quả
     */
    private fun checkNotificationSettingsFromSettings() {
        val issues = NotificationHelper.getNotificationIssues(requireContext(), "call_background_channel")
        
        if (issues.isEmpty()) {
            // Tất cả OK
            AlertDialog.Builder(requireContext())
                .setTitle("✅ Thông báo hoạt động tốt")
                .setMessage("Tất cả cài đặt thông báo đều OK! Bạn sẽ nhận được thông báo cuộc gọi đến/đi.")
                .setPositiveButton("Đóng", null)
                .show()
            return
        }
        
        // Có vấn đề - hiển thị dialog
        val issuesText = issues.joinToString("\n• ", prefix = "• ")
        
        AlertDialog.Builder(requireContext())
            .setTitle("⚠️ Vấn đề về thông báo")
            .setMessage("Phát hiện các vấn đề sau:\n\n$issuesText\n\nBạn có muốn mở cài đặt để sửa?")
            .setPositiveButton("Mở cài đặt") { _, _ ->
                // Mở notification settings
                NotificationHelper.openNotificationSettings(requireContext())
            }
            .setNeutralButton("Tắt tối ưu pin") { _, _ ->
                // Mở battery optimization settings
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    NotificationHelper.requestDisableBatteryOptimization(requireContext())
                }
            }
            .setNegativeButton("Đóng", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
