package com.example.mycall.ui.wallpaper

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import com.example.mycall.R
import com.example.mycall.databinding.ActivityWallpaperSelectionBinding
import com.example.mycall.ui.wallpaper.adapter.WallpaperAdapter
import com.example.mycall.ui.wallpaper.model.WallpaperItem
import com.example.mycall.utils.SoundManager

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

    }

    private fun loadWallpapers() {
        val wallpapers = listOf(
            WallpaperItem(drawableName = "bg_call1", name = "Wallpaper 1"),
            WallpaperItem(drawableName = "bg_call2", name = "Wallpaper 2"),
            WallpaperItem(drawableName = "bg_call3", name = "Wallpaper 3"),
            WallpaperItem(drawableName = "bg_call4", name = "Wallpaper 4"),
            WallpaperItem(drawableName = "bg_call5", name = "Wallpaper 5"),
            WallpaperItem(drawableName = "bg_call6", name = "Wallpaper 6"),
            WallpaperItem(drawableName = "bg_call7", name = "Wallpaper 7"),
            WallpaperItem(drawableName = "bg_call8", name = "Wallpaper 8"),
            WallpaperItem(drawableName = "bg_call9", name = "Wallpaper 9"),
            WallpaperItem(drawableName = "bg_call10", name = "Wallpaper 10"),
            WallpaperItem(drawableName = "bg_call11", name = "Wallpaper 11"),
            WallpaperItem(drawableName = "bg_call12", name = "Wallpaper 12"),
            WallpaperItem(drawableName = "bg_call13", name = "Wallpaper 13")
        )

        wallpaperAdapter.submitList(wallpapers)
    }

    /**
     * Hiển thị Dialog xác nhận khi chọn wallpaper
     */
    private fun showWallpaperConfirmationDialog(wallpaper: WallpaperItem) {
        AlertDialog.Builder(this)
            .setTitle("Set default background")
            .setMessage("Do you want to set \"${wallpaper.name}\" as default background for incoming and outgoing calls?")
            .setPositiveButton("Có") { _, _ ->
                soundManager.playKeyClickSound()
                saveSelectedWallpaper(wallpaper)
                Toast.makeText(this, "Set \"${wallpaper.name}\" as default background", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("No") { _, _ ->
                soundManager.playKeyClickSound()
                // Không làm gì, chỉ đóng dialog
            }
            .setNeutralButton("Preview") { _, _ ->
                soundManager.playKeyClickSound()
                // TODO: Implement preview functionality
                Toast.makeText(this, "Preview feature will be added later", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    /**
     * Lưu wallpaper đã chọn vào SharedPreferences
     */
    private fun saveSelectedWallpaper(wallpaper: WallpaperItem) {
        WallpaperManager.saveSelectedWallpaper(this, wallpaper)
    }

}
