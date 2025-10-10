package com.example.mycall.ui.blocking

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.databinding.ItemBlockedNumberBinding
import com.example.mycall.utils.SoundManager

/**
 * Adapter cho danh sách số bị chặn
 */
class BlockedNumbersAdapter(
    private val onRemoveClick: (String) -> Unit,
    private val onItemClick: (String) -> Unit
) : ListAdapter<BlockedNumbersActivity.BlockedNumberItem, BlockedNumbersAdapter.ViewHolder>(DiffCallback()) {
    
    private var soundManager: SoundManager? = null
    private var isSelectionMode = false
    private val selectedItems = mutableSetOf<String>()
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemBlockedNumberBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        if (soundManager == null) {
            soundManager = SoundManager.getInstance(parent.context)
        }
        return ViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
    
    fun setSelectionMode(enabled: Boolean) {
        isSelectionMode = enabled
        if (!enabled) {
            selectedItems.clear()
        }
        notifyDataSetChanged()
    }
    
    fun getSelectedItems(): Set<String> = selectedItems.toSet()
    
    fun isItemSelected(phoneNumber: String): Boolean = selectedItems.contains(phoneNumber)
    
    fun toggleItemSelection(phoneNumber: String) {
        if (selectedItems.contains(phoneNumber)) {
            selectedItems.remove(phoneNumber)
        } else {
            selectedItems.add(phoneNumber)
        }
        notifyDataSetChanged()
    }
    
    inner class ViewHolder(private val binding: ItemBlockedNumberBinding) : 
        RecyclerView.ViewHolder(binding.root) {
        
        fun bind(item: BlockedNumbersActivity.BlockedNumberItem) {
            binding.apply {
                tvPhoneNumber.text = item.phoneNumber
                
                // Selection mode UI
                if (isSelectionMode) {
                    checkboxSelect.visibility = View.VISIBLE
                    checkboxSelect.isChecked = selectedItems.contains(item.phoneNumber)
                    iconArrow.visibility = View.GONE
                    
                    // Click on item to toggle selection
                    root.setOnClickListener {
                        soundManager?.playKeyClickSound()
                        toggleItemSelection(item.phoneNumber)
                        onItemClick(item.phoneNumber)
                    }
                    
                    // Click on checkbox to toggle selection
                    checkboxSelect.setOnClickListener {
                        soundManager?.playKeyClickSound()
                        toggleItemSelection(item.phoneNumber)
                        onItemClick(item.phoneNumber)
                    }
                } else {
                    checkboxSelect.visibility = View.GONE
                    iconArrow.visibility = View.VISIBLE
                    root.setOnClickListener(null)
                    
                    // Click on arrow icon to remove number
                    iconArrow.setOnClickListener {
                        soundManager?.playKeyClickSound()
                        onRemoveClick(item.phoneNumber)
                    }
                }
            }
        }
    }
    
    class DiffCallback : DiffUtil.ItemCallback<BlockedNumbersActivity.BlockedNumberItem>() {
        override fun areItemsTheSame(
            oldItem: BlockedNumbersActivity.BlockedNumberItem,
            newItem: BlockedNumbersActivity.BlockedNumberItem
        ): Boolean {
            return oldItem.phoneNumber == newItem.phoneNumber
        }
        
        override fun areContentsTheSame(
            oldItem: BlockedNumbersActivity.BlockedNumberItem,
            newItem: BlockedNumbersActivity.BlockedNumberItem
        ): Boolean {
            return oldItem == newItem
        }
    }
}
