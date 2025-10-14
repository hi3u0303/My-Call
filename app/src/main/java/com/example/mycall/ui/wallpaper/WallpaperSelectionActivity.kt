package com.example.mycall.ui.wallpaper

import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.Window
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import com.example.mycall.R
import com.example.mycall.databinding.ActivityWallpaperSelectionBinding
import com.example.mycall.databinding.DialogResetDefaultBackgroundBinding
import com.example.mycall.databinding.DialogWallpaperConfirmationBinding
import com.example.mycall.ui.call.CallActivity
import com.example.mycall.ui.wallpaper.adapter.WallpaperAdapter
import com.example.mycall.ui.wallpaper.model.WallpaperItem
import com.example.mycall.utils.SoundManager
import com.example.mycall.utils.AnalyticsHelper

class WallpaperSelectionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWallpaperSelectionBinding
    private lateinit var wallpaperAdapter: WallpaperAdapter
    private val soundManager: SoundManager by lazy { SoundManager.getInstance(this) }
    private var selectedWallpaper: WallpaperItem? = null


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWallpaperSelectionBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupRecyclerView()
        setupClickListeners()
        loadWallpapers()
    }

    private fun setupRecyclerView() {
        wallpaperAdapter = WallpaperAdapter { wallpaper ->
            selectedWallpaper = wallpaper
            wallpaperAdapter.updateSelection(wallpaper)
            showWallpaperConfirmationDialog(wallpaper)
        }

        binding.rvWallpapers.apply {
            layoutManager = GridLayoutManager(this@WallpaperSelectionActivity, 2)
            adapter = wallpaperAdapter
        }
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            soundManager.playKeyClickSound()
            finish()
        }

        binding.btnDefaultBackground.setOnClickListener {
            soundManager.playKeyClickSound()
            showDefaultBackgroundConfirmationDialog()
        }
    }

    private fun loadWallpapers() {
        val wallpapers = listOf(
            WallpaperItem(drawableName = "bg_call1", name = "Wallpaper 1", isDark = true),
            WallpaperItem(drawableName = "bg_call2", name = "Wallpaper 2", isDark = false),
            WallpaperItem(drawableName = "bg_call3", name = "Wallpaper 3", isDark = false),
            WallpaperItem(drawableName = "bg_call4", name = "Wallpaper 4", isDark = true),
            WallpaperItem(drawableName = "bg_call5", name = "Wallpaper 5", isDark = false),
            WallpaperItem(drawableName = "bg_call6", name = "Wallpaper 6", isDark = true),
            WallpaperItem(drawableName = "bg_call7", name = "Wallpaper 7", isDark = false),
            WallpaperItem(drawableName = "bg_call8", name = "Wallpaper 8", isDark = false),
            WallpaperItem(drawableName = "bg_call9", name = "Wallpaper 9", isDark = true),
            WallpaperItem(drawableName = "bg_call10", name = "Wallpaper 10", isDark = false),
            WallpaperItem(drawableName = "bg_call11", name = "Wallpaper 11", isDark = false),
            WallpaperItem(drawableName = "bg_call12", name = "Wallpaper 12", isDark = false),
            WallpaperItem(drawableName = "bg_call13", name = "Wallpaper 13", isDark = true)
        )

        wallpaperAdapter.submitList(wallpapers)
    }

    /**
     * Hiển thị Dialog xác nhận khi chọn wallpaper (Custom Dialog)
     */
    private fun showWallpaperConfirmationDialog(wallpaper: WallpaperItem) {
        // Tạo custom dialog với layout mới
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        
        // Inflate custom dialog layout
        val dialogBinding = DialogWallpaperConfirmationBinding.inflate(layoutInflater)
        dialog.setContentView(dialogBinding.root)
        
        // Cấu hình dialog properties
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(
                (resources.displayMetrics.widthPixels * 0.85).toInt(),
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        
        // Set message động với tên wallpaper
        dialogBinding.tvMessage.text = "Do you want to set \"${wallpaper.name}\" as default background for incoming and outgoing calls?"
        
        // Preview button - Xem trước wallpaper
        dialogBinding.btnPreview.setOnClickListener {
            soundManager.playKeyClickSound()
            showPreview(wallpaper)
            dialog.dismiss()
        }
        
        // Cancel button - Hủy và xóa selection
        dialogBinding.btnCancel.setOnClickListener {
            soundManager.playKeyClickSound()
            wallpaperAdapter.clearSelection()
            dialog.dismiss()
        }
        
        // Set button - Lưu wallpaper và hiển thị thông báo
        dialogBinding.btnSet.setOnClickListener {
            soundManager.playKeyClickSound()
            saveSelectedWallpaper(wallpaper)
            Toast.makeText(
                this, 
                "\"${wallpaper.name}\" set as default background", 
                Toast.LENGTH_SHORT
            ).show()
            wallpaperAdapter.clearSelection()
            dialog.dismiss()
        }
        
        // Xử lý khi dialog bị dismiss (tap outside hoặc back button)
        dialog.setOnDismissListener {
            wallpaperAdapter.clearSelection()
        }
        
        // Cho phép cancel bằng back button hoặc tap outside
        dialog.setCancelable(true)
        dialog.setCanceledOnTouchOutside(true)
        
        dialog.show()
    }

    /**
     * Lưu wallpaper đã chọn vào SharedPreferences
     */
    private fun saveSelectedWallpaper(wallpaper: WallpaperItem) {
        WallpaperManager.saveSelectedWallpaper(this, wallpaper)
        
        // Log analytics event
        AnalyticsHelper.logWallpaperChanged("custom_${wallpaper.drawableName}")
    }
    
    /**
     * Hiển thị preview wallpaper trong CallActivity
     */
    private fun showPreview(wallpaper: WallpaperItem) {
        try {
            // Tạo Contact mặc định cho preview
            val previewContact = com.example.mycall.data.contact.Contact(
                id = 0L,
                displayName = "Preview Contact",
                phoneNumber = "0123456789",
                simId = -1,
                simName = "Preview",
                photoUri = null,
                email = null,
                isFavorite = false,
                note = null,
                isEmergency = false,
                isBlocked = false
            )
            
            // Tạo Intent để mở CallActivity với preview mode
            val intent = Intent(this, com.example.mycall.ui.call.CallActivity::class.java).apply {
                // Set fake call mode để không kết nối service thực
                putExtra(com.example.mycall.fake.FakeCallManager.EXTRA_FAKE_CALL, true)
                putExtra(com.example.mycall.fake.FakeCallManager.EXTRA_FAKE_CALL_CONTACT, previewContact)
                
                // Dữ liệu mặc định cho preview
                putExtra(CallActivity.EXTRA_CALL_DISPLAY_NAME, previewContact.displayName)
                putExtra(CallActivity.EXTRA_CALL_HANDLE, previewContact.phoneNumber)
                
                // Pass wallpaper để preview
                val drawableResId = resources.getIdentifier(
                    wallpaper.drawableName,
                    "drawable",
                    packageName
                )
                putExtra("background_type", "resource")
                putExtra("background_res", drawableResId)
                putExtra("is_preview_mode", true)
                
                // Pass isDark để áp dụng theme cho preview
                putExtra("preview_is_dark", wallpaper.isDark)
                
                // Flags để activity mở như một task mới
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            
            startActivity(intent)
            Log.d("WallpaperSelection", "Preview started for wallpaper: ${wallpaper.name}")
        } catch (e: Exception) {
            Log.e("WallpaperSelection", "Error showing preview", e)
            Toast.makeText(this, "Unable to show preview", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Hiển thị Dialog xác nhận khi reset về background mặc định (Custom Dialog)
     */
    private fun showDefaultBackgroundConfirmationDialog() {
        val defaultWallpaper = WallpaperItem(drawableName = "bg_call", name = "Default Background", isDark = false)
        
        // Tạo custom dialog với layout mới
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        
        // Inflate custom dialog layout
        val dialogBinding = DialogResetDefaultBackgroundBinding.inflate(layoutInflater)
        dialog.setContentView(dialogBinding.root)
        
        // Cấu hình dialog properties
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(
                (resources.displayMetrics.widthPixels * 0.85).toInt(),
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        
        // Cancel button - Hủy thao tác
        dialogBinding.btnCancel.setOnClickListener {
            soundManager.playKeyClickSound()
            wallpaperAdapter.clearSelection()
            dialog.dismiss()
        }
        
        // Reset button - Reset về background mặc định
        dialogBinding.btnReset.setOnClickListener {
            soundManager.playKeyClickSound()
            saveSelectedWallpaper(defaultWallpaper)
            Toast.makeText(
                this, 
                "Background reset to default", 
                Toast.LENGTH_SHORT
            ).show()
            wallpaperAdapter.clearSelection()
            dialog.dismiss()
        }
        
        // Xử lý khi dialog bị dismiss (tap outside hoặc back button)
        dialog.setOnDismissListener {
            wallpaperAdapter.clearSelection()
        }
        
        // Cho phép cancel bằng back button hoặc tap outside
        dialog.setCancelable(true)
        dialog.setCanceledOnTouchOutside(true)
        
        dialog.show()
    }

}
