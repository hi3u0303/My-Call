package com.example.mycall.fake

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.R

/**
 * Adapter để hiển thị danh sách background trong grid
 */
class BackgroundAdapter(
    private val backgrounds: List<Int>,
    private val onBackgroundSelected: (Int) -> Unit
) : RecyclerView.Adapter<BackgroundAdapter.BackgroundViewHolder>() {

    private var selectedPosition = -1

    inner class BackgroundViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageBackground: ImageView = itemView.findViewById(R.id.image_background)
        val viewSelectedIndicator: View = itemView.findViewById(R.id.view_selected_indicator)
        val imageCheckMark: ImageView = itemView.findViewById(R.id.image_check_mark)

        init {
            itemView.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    val previousPosition = selectedPosition
                    selectedPosition = position
                    
                    // Notify changes
                    if (previousPosition != -1) {
                        notifyItemChanged(previousPosition)
                    }
                    notifyItemChanged(position)
                    
                    // Callback
                    onBackgroundSelected(backgrounds[position])
                }
            }
        }

        fun bind(backgroundRes: Int, isSelected: Boolean) {
            imageBackground.setImageResource(backgroundRes)
            
            if (isSelected) {
                viewSelectedIndicator.visibility = View.VISIBLE
                imageCheckMark.visibility = View.VISIBLE
            } else {
                viewSelectedIndicator.visibility = View.GONE
                imageCheckMark.visibility = View.GONE
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BackgroundViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_background, parent, false)
        return BackgroundViewHolder(view)
    }

    override fun onBindViewHolder(holder: BackgroundViewHolder, position: Int) {
        holder.bind(backgrounds[position], position == selectedPosition)
    }

    override fun getItemCount(): Int = backgrounds.size

    fun getSelectedBackground(): Int? {
        return if (selectedPosition != -1) backgrounds[selectedPosition] else null
    }
}

