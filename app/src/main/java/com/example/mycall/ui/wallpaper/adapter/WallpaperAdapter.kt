package com.example.mycall.ui.wallpaper.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.bumptech.glide.request.RequestOptions
import com.example.mycall.R
import com.example.mycall.ui.wallpaper.model.WallpaperItem
import com.example.mycall.utils.SoundManager

class WallpaperAdapter(
    private val onWallpaperClick: (WallpaperItem) -> Unit
) : ListAdapter<WallpaperItem, WallpaperAdapter.WallpaperViewHolder>(WallpaperDiffCallback()) {

    private var selectedWallpaper: WallpaperItem? = null
    private var soundManager: SoundManager? = null

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WallpaperViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_wallpaper, parent, false)
        if (soundManager == null) {
            soundManager = SoundManager.getInstance(parent.context)
        }
        return WallpaperViewHolder(view)
    }

    override fun onBindViewHolder(holder: WallpaperViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    fun updateSelection(wallpaper: WallpaperItem) {
        val previousSelected = selectedWallpaper
        selectedWallpaper = wallpaper
        
        // Thông báo thay đổi cho cả lựa chọn trước đó và hiện tại
        previousSelected?.let { 
            val previousIndex = currentList.indexOf(it)
            if (previousIndex != -1) {
                notifyItemChanged(previousIndex)
            }
        }
        
        val currentIndex = currentList.indexOf(wallpaper)
        if (currentIndex != -1) {
            notifyItemChanged(currentIndex)
        }
    }
    
    fun clearSelection() {
        val previousSelected = selectedWallpaper
        selectedWallpaper = null
        
        // Thông báo thay đổi cho lựa chọn trước đó để ẩn dấu kiểm
        previousSelected?.let {
            val previousIndex = currentList.indexOf(it)
            if (previousIndex != -1) {
                notifyItemChanged(previousIndex)
            }
        }
    }

    inner class WallpaperViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivWallpaper: ImageView = itemView.findViewById(R.id.iv_wallpaper)
        private val tvWallpaperName: TextView = itemView.findViewById(R.id.tv_wallpaper_name)
        private val overlaySelected: View = itemView.findViewById(R.id.overlay_selected)
        private val ivCheckmark: ImageView = itemView.findViewById(R.id.iv_checkmark)

        fun bind(wallpaper: WallpaperItem) {
            tvWallpaperName.text = wallpaper.name
            
            // Load image từ drawable resource
            val drawableResId = itemView.context.resources.getIdentifier(
                wallpaper.drawableName,
                "drawable",
                itemView.context.packageName
            )
            
            Glide.with(itemView.context)
                .load(drawableResId)
                .apply(
                    RequestOptions()
                        .placeholder(R.drawable.ic_person_placeholder) // Placeholder while loading
                        .error(R.drawable.ic_person_placeholder) // Error image if load fails
                        .transform(RoundedCorners(12)) // Rounded corners - giảm radius để giảm viền trắng
                        .centerCrop()
                )
                .into(ivWallpaper)
            
            // Show selection state
            val isSelected = selectedWallpaper?.drawableName == wallpaper.drawableName
            overlaySelected.visibility = if (isSelected) View.VISIBLE else View.GONE
            ivCheckmark.visibility = if (isSelected) View.VISIBLE else View.GONE
            
            itemView.setOnClickListener {
                soundManager?.playKeyClickSound()
                onWallpaperClick(wallpaper)
            }
        }
    }

    class WallpaperDiffCallback : DiffUtil.ItemCallback<WallpaperItem>() {
        override fun areItemsTheSame(oldItem: WallpaperItem, newItem: WallpaperItem): Boolean {
            return oldItem.drawableName == newItem.drawableName
        }

        override fun areContentsTheSame(oldItem: WallpaperItem, newItem: WallpaperItem): Boolean {
            return oldItem == newItem
        }
    }
}
