package com.example.mycall.ui.wallpaper

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import com.example.mycall.R
import com.example.mycall.databinding.ActivityWallpaperSelectionBinding
import com.example.mycall.ui.wallpaper.adapter.WallpaperAdapter
import com.example.mycall.ui.wallpaper.model.WallpaperItem

class WallpaperSelectionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWallpaperSelectionBinding
    private lateinit var wallpaperAdapter: WallpaperAdapter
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
            // TODO: Apply wallpaper
            Toast.makeText(this, "Wallpaper selected: ${wallpaper.name}", Toast.LENGTH_SHORT).show()
        }

        binding.rvWallpapers.apply {
            layoutManager = GridLayoutManager(this@WallpaperSelectionActivity, 2)
            adapter = wallpaperAdapter
        }
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            finish()
        }

    }

    private fun loadWallpapers() {
        val wallpapers = listOf(
            WallpaperItem(
                id = 1,
                name = "watercolor-moutain BG",
                imageRes = R.drawable.bg_theme1
            ),
            WallpaperItem(
                id = 2,
                name = "Pathway Japan",
                imageRes = R.drawable.bg_theme2
            ),
            WallpaperItem(
                id = 3,
                name = "Panda",
                imageRes = R.drawable.bg_theme3
            ),
            WallpaperItem(
                id = 4,
                name = "Black sky wallpaper",
                imageRes = R.drawable.bg_theme4
            ),
            WallpaperItem(
                id = 5,
                name = "Cat and field",
                imageRes = R.drawable.bg_theme5
            ),
            WallpaperItem(
                id = 6,
                name = "Black Wallpaper Iphone",
                imageRes = R.drawable.bg_theme6
            )
        )

        wallpaperAdapter.submitList(wallpapers)
    }

}
