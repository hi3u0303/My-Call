package com.example.mycall.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.R
import com.example.mycall.data.contact.Contact
import kotlin.math.abs

class ContactAdapter(
    private val contactList: List<Contact>,
    private val onCallClick: (Contact) -> Unit,
    private val onFavoriteClick: (Contact) -> Unit
) : RecyclerView.Adapter<ContactAdapter.ContactViewHolder>() {

    class ContactViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val textContactInitial: TextView = itemView.findViewById(R.id.text_contact_initial)
        val textContactName: TextView = itemView.findViewById(R.id.text_contact_name)
        val textContactNumber: TextView = itemView.findViewById(R.id.text_contact_number)
        val textContactSim: TextView = itemView.findViewById(R.id.text_contact_sim)
        val buttonCallContact: ImageButton = itemView.findViewById(R.id.button_call_contact)
        val buttonFavoriteContact: ImageButton = itemView.findViewById(R.id.button_favorite_contact)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ContactViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_contact, parent, false)
        return ContactViewHolder(view)
    }

    override fun onBindViewHolder(holder: ContactViewHolder, position: Int) {
        val contact = contactList[position]
        
        // Hiển thị thông tin liên lạc
        holder.textContactName.text = contact.displayName
        holder.textContactNumber.text = contact.phoneNumber
        holder.textContactSim.text = contact.simName
        
        // Hiển thị chữ cái đầu
        holder.textContactInitial.text = Contact.getInitials(contact.displayName)
        
        // Thiết lập màu avatar dựa trên chữ cái đầu
        val avatarColors = listOf(
            android.R.color.holo_blue_dark,
            android.R.color.holo_green_dark,
            android.R.color.holo_orange_dark,
            android.R.color.holo_purple,
            android.R.color.holo_red_dark
        )
        val colorIndex = abs(contact.displayName.hashCode()) % avatarColors.size
        try {
            holder.textContactInitial.setBackgroundColor(
                holder.itemView.context.getColor(avatarColors[colorIndex])
            )
        } catch (e: Exception) {
            // Fallback to default color if there's any issue
            holder.textContactInitial.setBackgroundColor(
                holder.itemView.context.getColor(android.R.color.holo_blue_dark)
            )
        }
        
        // Thiết lập trạng thái yêu thích
        if (contact.isFavorite) {
            holder.buttonFavoriteContact.setImageResource(R.drawable.ic_star_filled)
            holder.buttonFavoriteContact.alpha = 1.0f
        } else {
            holder.buttonFavoriteContact.setImageResource(R.drawable.ic_star_outline)
            holder.buttonFavoriteContact.alpha = 0.6f
        }
        
        // Thiết lập click listeners
        holder.buttonCallContact.setOnClickListener {
            onCallClick(contact)
        }
        
        holder.buttonFavoriteContact.setOnClickListener {
            onFavoriteClick(contact)
        }
        
        // Click vào item để xem chi tiết
        holder.itemView.setOnClickListener {
            // TODO: Implement contact detail view
        }
    }

    override fun getItemCount(): Int = contactList.size
}
