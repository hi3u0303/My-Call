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
            WallpaperItem(
                id = 1,
                name = "Watercolor Mountain BG",
                imageUrl = "https://images.unsplash.com/photo-1506905925346-21bda4d32df4?w=800&h=1200&fit=crop&crop=center",
                thumbnailUrl = "https://images.unsplash.com/photo-1506905925346-21bda4d32df4?w=200&h=300&fit=crop&crop=center"
            ),
            WallpaperItem(
                id = 2,
                name = "Pathway Japan",
                imageUrl = "https://images.unsplash.com/photo-1493976040374-85c8e12f0c0e?w=800&h=1200&fit=crop&crop=center",
                thumbnailUrl = "https://images.unsplash.com/photo-1493976040374-85c8e12f0c0e?w=200&h=300&fit=crop&crop=center"
            ),
            WallpaperItem(
                id = 3,
                name = "Panda",
                imageUrl = "https://images.unsplash.com/photo-1525385133512-2f3bdd039054?w=800&h=1200&fit=crop&crop=center",
                thumbnailUrl = "https://images.unsplash.com/photo-1525385133512-2f3bdd039054?w=200&h=300&fit=crop&crop=center"
            ),
            WallpaperItem(
                id = 4,
                name = "Black Sky Wallpaper",
                imageUrl = "https://images.unsplash.com/photo-1419242902214-272b3f66ee7a?w=800&h=1200&fit=crop&crop=center",
                thumbnailUrl = "https://images.unsplash.com/photo-1419242902214-272b3f66ee7a?w=200&h=300&fit=crop&crop=center"
            ),
            WallpaperItem(
                id = 5,
                name = "Cat and Field",
                imageUrl = "https://images.unsplash.com/photo-1514888286974-6c03e2ca1dba?w=800&h=1200&fit=crop&crop=center",
                thumbnailUrl = "https://images.unsplash.com/photo-1514888286974-6c03e2ca1dba?w=200&h=300&fit=crop&crop=center"
            ),
            WallpaperItem(
                id = 6,
                name = "Black Wallpaper iPhone",
                imageUrl = "https://images.unsplash.com/photo-1518709268805-4e9042af2176?w=800&h=1200&fit=crop&crop=center",
                thumbnailUrl = "https://images.unsplash.com/photo-1518709268805-4e9042af2176?w=200&h=300&fit=crop&crop=center"
            )
        )

        wallpaperAdapter.submitList(wallpapers)
    }

    /**
     * Hiển thị Dialog xác nhận khi chọn wallpaper
     */
    private fun showWallpaperConfirmationDialog(wallpaper: WallpaperItem) {
        AlertDialog.Builder(this)
            .setTitle("Đặt nền mặc định")
            .setMessage("Bạn có muốn đặt \"${wallpaper.name}\" làm nền mặc định cho cuộc gọi đến và gọi đi không?")
            .setPositiveButton("Có") { _, _ ->
                soundManager.playKeyClickSound()
                saveSelectedWallpaper(wallpaper)
                Toast.makeText(this, "Đã đặt \"${wallpaper.name}\" làm nền mặc định", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Không") { _, _ ->
                soundManager.playKeyClickSound()
                // Không làm gì, chỉ đóng dialog
            }
            .setNeutralButton("Xem trước") { _, _ ->
                soundManager.playKeyClickSound()
                // TODO: Implement preview functionality
                Toast.makeText(this, "Tính năng xem trước sẽ được thêm sau", Toast.LENGTH_SHORT).show()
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
