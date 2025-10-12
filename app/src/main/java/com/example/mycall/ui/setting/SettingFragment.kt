package com.example.mycall.ui.setting

import android.app.Dialog
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.mycall.R
import com.example.mycall.databinding.FragmentSettingBinding
import com.example.mycall.ui.blocking.BlockedNumbersActivity
import com.example.mycall.ui.wallpaper.WallpaperSelectionActivity
import com.example.mycall.utils.SoundManager
import com.example.mycall.utils.ThemeHelper
import com.example.mycall.fake.FakeCallActivity
import com.example.mycall.ui.onboarding.OnboardingActivity
import com.example.mycall.ui.onboarding.PrivacyPolicyActivity
import com.example.mycall.data.sim.SIMHelper
import com.example.mycall.ui.keypad.SIMSelectionDialog
import com.example.mycall.utils.AnalyticsHelper

class SettingFragment : Fragment() {

    private var _binding: FragmentSettingBinding? = null
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var soundManager: SoundManager
    private lateinit var simHelper: SIMHelper

    // Thuộc tính này chỉ hợp lệ giữa onCreateView và
    // onDestroyView.
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingBinding.inflate(inflater, container, false)
        val root: View = binding.root

        // Khởi tạo SharedPreferences và SoundManager
        sharedPreferences = requireContext().getSharedPreferences("app_settings", 0)
        soundManager = SoundManager.getInstance(requireContext())
        simHelper = SIMHelper(requireContext())
        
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
        
        // Test Onboarding card
        binding.cardTestOnboarding.setOnClickListener {
            soundManager.playKeyClickSound()
            testOnboardingScreen()
        }
        
        // Test Privacy Policy card
        binding.cardTestPrivacy.setOnClickListener {
            soundManager.playKeyClickSound()
            testPrivacyPolicyScreen()
        }
        
        // Test SIM Selection Dialog card
        binding.cardTestSimSelection.setOnClickListener {
            soundManager.playKeyClickSound()
            testSIMSelectionDialog()
        }
        
        // Test Crashlytics card
        binding.cardTestCrashlytics.setOnClickListener {
            soundManager.playKeyClickSound()
            testCrashlytics()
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
        
        // Load và hiển thị theme hiện tại
        updateThemeDisplay()
    }
    
    private fun updateThemeDisplay() {
        val currentTheme = ThemeHelper.getSavedTheme(requireContext())
        binding.textCurrentTheme.text = ThemeHelper.getThemeDisplayName(currentTheme)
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
        // Tạo dialog
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_theme_selection)
        
        // Làm trong suốt background của dialog window để hiển thị viền bo góc
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        
        dialog.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        
        // Lấy theme hiện tại
        val currentTheme = ThemeHelper.getSavedTheme(requireContext())
        
        // Setup radio group
        val radioGroup = dialog.findViewById<RadioGroup>(R.id.radio_group_theme)
        val radioLight = dialog.findViewById<RadioButton>(R.id.radio_light)
        val radioDark = dialog.findViewById<RadioButton>(R.id.radio_dark)
        val radioSystem = dialog.findViewById<RadioButton>(R.id.radio_system)
        
        // Check radio button theo theme hiện tại
        when (currentTheme) {
            ThemeHelper.THEME_LIGHT -> radioLight.isChecked = true
            ThemeHelper.THEME_DARK -> radioDark.isChecked = true
            ThemeHelper.THEME_SYSTEM -> radioSystem.isChecked = true
        }
        
        // Setup buttons
        val btnCancel = dialog.findViewById<Button>(R.id.btn_cancel)
        val btnApply = dialog.findViewById<Button>(R.id.btn_apply)
        
        btnCancel.setOnClickListener {
            soundManager.playKeyClickSound()
            dialog.dismiss()
        }
        
        btnApply.setOnClickListener {
            soundManager.playKeyClickSound()
            
            // Xác định theme được chọn
            val selectedTheme = when (radioGroup.checkedRadioButtonId) {
                R.id.radio_light -> ThemeHelper.THEME_LIGHT
                R.id.radio_dark -> ThemeHelper.THEME_DARK
                R.id.radio_system -> ThemeHelper.THEME_SYSTEM
                else -> ThemeHelper.THEME_SYSTEM
            }
            
            // Log analytics event
            AnalyticsHelper.logThemeChanged(ThemeHelper.getThemeDisplayName(selectedTheme).lowercase())
            
            // Lưu và áp dụng theme
            ThemeHelper.saveTheme(requireContext(), selectedTheme)
            ThemeHelper.applyTheme(selectedTheme)
            
            // Update hiển thị theme hiện tại
            updateThemeDisplay()
            
            Toast.makeText(
                requireContext(),
                "Theme changed to ${ThemeHelper.getThemeDisplayName(selectedTheme)}",
                Toast.LENGTH_SHORT
            ).show()
            
            dialog.dismiss()
        }
        
        dialog.show()
    }
    
    private fun saveKeyboardSoundSetting(enabled: Boolean) {
        sharedPreferences.edit().putBoolean("keyboard_sound", enabled).apply()
        android.util.Log.d("SettingFragment", "Keyboard sound setting saved: $enabled")
        
        // Log analytics event
        AnalyticsHelper.logKeyboardSoundToggled(enabled)
        
        Toast.makeText(requireContext(), 
            if (enabled) "Keyboard sound enabled" else "Keyboard sound disabled", 
            Toast.LENGTH_SHORT).show()
    }
    
    private fun saveKeyboardVibrateSetting(enabled: Boolean) {
        sharedPreferences.edit().putBoolean("keyboard_vibrate", enabled).apply()
        
        // Log analytics event
        AnalyticsHelper.logKeyboardVibrateToggled(enabled)
        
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
    
    private fun testOnboardingScreen() {
        val currentTheme = ThemeHelper.getSavedTheme(requireContext())
        val themeName = ThemeHelper.getThemeDisplayName(currentTheme)
        
        Toast.makeText(
            requireContext(),
            "Opening Onboarding in $themeName mode",
            Toast.LENGTH_SHORT
        ).show()
        
        val intent = Intent(requireContext(), OnboardingActivity::class.java)
        startActivity(intent)
    }
    
    private fun testPrivacyPolicyScreen() {
        val currentTheme = ThemeHelper.getSavedTheme(requireContext())
        val themeName = ThemeHelper.getThemeDisplayName(currentTheme)
        
        Toast.makeText(
            requireContext(),
            "Opening Privacy Policy in $themeName mode",
            Toast.LENGTH_SHORT
        ).show()
        
        val intent = Intent(requireContext(), PrivacyPolicyActivity::class.java)
        startActivity(intent)
    }
    
    private fun testSIMSelectionDialog() {
        val availableSIMs = simHelper.getAvailableSIMCards()
        
        if (availableSIMs.isEmpty()) {
            Toast.makeText(
                requireContext(),
                "No SIM cards found",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        
        Toast.makeText(
            requireContext(),
            "Opening SIM Selection Dialog (${availableSIMs.size} SIM${if (availableSIMs.size > 1) "s" else ""} found)",
            Toast.LENGTH_SHORT
        ).show()
        
        val dialog = SIMSelectionDialog(availableSIMs) { selectedSIM ->
            Toast.makeText(
                requireContext(),
                "Selected: ${selectedSIM.displayName} (${selectedSIM.carrierName})",
                Toast.LENGTH_SHORT
            ).show()
        }
        
        dialog.show(parentFragmentManager, "sim_selection_dialog")
    }
    
    private fun testCrashlytics() {
        // Hiển thị dialog xác nhận
        android.app.AlertDialog.Builder(requireContext())
            .setTitle("⚠️ Test Firebase Crashlytics")
            .setMessage(
                "This will crash the app immediately to test Crashlytics.\n\n" +
                "After crash:\n" +
                "1. Reopen the app\n" +
                "2. Wait 5-10 minutes\n" +
                "3. Check Firebase Console\n\n" +
                "Continue?"
            )
            .setPositiveButton("💥 Force Crash") { _, _ ->
                // Log context trước khi crash
                AnalyticsHelper.logCrashMessage("User triggered test crash from Settings")
                AnalyticsHelper.setCustomKey("crash_source", "settings_test_button")
                AnalyticsHelper.setCustomKey("app_version", "2.0")
                
                Toast.makeText(
                    requireContext(),
                    "Crashing in 2 seconds...",
                    Toast.LENGTH_SHORT
                ).show()
                
                // Delay 2 giây để user thấy toast message
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    // Force crash để test Crashlytics
                    AnalyticsHelper.forceTestCrash()
                }, 2000)
            }
            .setNegativeButton("Cancel", null)
            .setIcon(android.R.drawable.ic_dialog_alert)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
