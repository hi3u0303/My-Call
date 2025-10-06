package com.example.mycall.ui.wallpaper.adapter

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

class WallpaperAdapter(
    private val onWallpaperClick: (WallpaperItem) -> Unit
) : ListAdapter<WallpaperItem, WallpaperAdapter.WallpaperViewHolder>(WallpaperDiffCallback()) {

    private var selectedWallpaper: WallpaperItem? = null

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WallpaperViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_wallpaper, parent, false)
        return WallpaperViewHolder(view)
    }

    override fun onBindViewHolder(holder: WallpaperViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    fun updateSelection(wallpaper: WallpaperItem) {
        val previousSelected = selectedWallpaper
        selectedWallpaper = wallpaper
        
        // Notify changes for both previous and current selection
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

    inner class WallpaperViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivWallpaper: ImageView = itemView.findViewById(R.id.iv_wallpaper)
        private val tvWallpaperName: TextView = itemView.findViewById(R.id.tv_wallpaper_name)
        private val overlaySelected: View = itemView.findViewById(R.id.overlay_selected)
        private val ivCheckmark: ImageView = itemView.findViewById(R.id.iv_checkmark)

        fun bind(wallpaper: WallpaperItem) {
            tvWallpaperName.text = wallpaper.name
            
            // Load image from URL using Glide
            Glide.with(itemView.context)
                .load(wallpaper.imageUrl)
                .apply(
                    RequestOptions()
                        .placeholder(R.drawable.ic_person_placeholder) // Placeholder while loading
                        .error(R.drawable.ic_person_placeholder) // Error image if load fails
                        .transform(RoundedCorners(16)) // Rounded corners
                        .centerCrop()
                )
                .into(ivWallpaper)
            
            // Show selection state
            val isSelected = selectedWallpaper?.id == wallpaper.id
            overlaySelected.visibility = if (isSelected) View.VISIBLE else View.GONE
            ivCheckmark.visibility = if (isSelected) View.VISIBLE else View.GONE
            
            itemView.setOnClickListener {
                onWallpaperClick(wallpaper)
            }
        }
    }

    class WallpaperDiffCallback : DiffUtil.ItemCallback<WallpaperItem>() {
        override fun areItemsTheSame(oldItem: WallpaperItem, newItem: WallpaperItem): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: WallpaperItem, newItem: WallpaperItem): Boolean {
            return oldItem == newItem
        }
    }
}
