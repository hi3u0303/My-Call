package com.example.mycall.ui.blocking

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.databinding.ItemBlockedNumberBinding

/**
 * Adapter cho danh sách số bị chặn
 */
class BlockedNumbersAdapter(
    private val onRemoveClick: (String) -> Unit,
    private val onViewDetailsClick: (String) -> Unit
) : ListAdapter<BlockedNumbersFragment.BlockedNumberItem, BlockedNumbersAdapter.ViewHolder>(DiffCallback()) {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemBlockedNumberBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
    
    inner class ViewHolder(private val binding: ItemBlockedNumberBinding) : 
        RecyclerView.ViewHolder(binding.root) {
        
        fun bind(item: BlockedNumbersFragment.BlockedNumberItem) {
            binding.apply {
                tvPhoneNumber.text = item.phoneNumber
                
                btnRemove.setOnClickListener {
                    onRemoveClick(item.phoneNumber)
                }
                
                btnViewDetails.setOnClickListener {
                    onViewDetailsClick(item.phoneNumber)
                }
            }
        }
    }
    
    class DiffCallback : DiffUtil.ItemCallback<BlockedNumbersFragment.BlockedNumberItem>() {
        override fun areItemsTheSame(
            oldItem: BlockedNumbersFragment.BlockedNumberItem,
            newItem: BlockedNumbersFragment.BlockedNumberItem
        ): Boolean {
            return oldItem.phoneNumber == newItem.phoneNumber
        }
        
        override fun areContentsTheSame(
            oldItem: BlockedNumbersFragment.BlockedNumberItem,
            newItem: BlockedNumbersFragment.BlockedNumberItem
        ): Boolean {
            return oldItem == newItem
        }
    }
}
