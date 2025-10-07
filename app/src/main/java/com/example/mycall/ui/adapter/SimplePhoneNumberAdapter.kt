package com.example.mycall.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.R

class SimplePhoneNumberAdapter(
    private val phoneNumbers: List<String>,
    private val onCallClick: (String) -> Unit,
    private val onLongPress: (android.view.View, String) -> Unit
) : RecyclerView.Adapter<SimplePhoneNumberAdapter.PhoneNumberViewHolder>() {

    class PhoneNumberViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val textPhoneNumber: TextView = itemView.findViewById(R.id.text_phone_number)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PhoneNumberViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_phone_number, parent, false)
        return PhoneNumberViewHolder(view)
    }

    override fun onBindViewHolder(holder: PhoneNumberViewHolder, position: Int) {
        val phoneNumber = phoneNumbers[position]
        holder.textPhoneNumber.text = phoneNumber
        
        // Click listener cho toàn bộ item (vì layout có selectableItemBackground)
        holder.itemView.setOnClickListener {
            onCallClick(phoneNumber)
        }
        
        // Long press listener để hiển thị popup menu copy
        holder.itemView.setOnLongClickListener { view ->
            onLongPress(view, phoneNumber)
            true // Return true to consume the long press event
        }
    }

    override fun getItemCount(): Int = phoneNumbers.size
}
