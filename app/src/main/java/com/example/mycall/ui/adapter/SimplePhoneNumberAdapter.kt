package com.example.mycall.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.R

class SimplePhoneNumberAdapter(
    private val phoneNumbers: List<String>,
    private val onCallClick: (String) -> Unit
) : RecyclerView.Adapter<SimplePhoneNumberAdapter.PhoneNumberViewHolder>() {

    class PhoneNumberViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val textPhoneNumber: TextView = itemView.findViewById(R.id.text_phone_number)
        val btnCall: ImageView = itemView.findViewById(R.id.btn_call)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PhoneNumberViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_phone_number, parent, false)
        return PhoneNumberViewHolder(view)
    }

    override fun onBindViewHolder(holder: PhoneNumberViewHolder, position: Int) {
        val phoneNumber = phoneNumbers[position]
        holder.textPhoneNumber.text = phoneNumber
        
        holder.btnCall.setOnClickListener {
            onCallClick(phoneNumber)
        }
        
        holder.itemView.setOnClickListener {
            onCallClick(phoneNumber)
        }
    }

    override fun getItemCount(): Int = phoneNumbers.size
}
