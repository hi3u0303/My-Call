package com.example.mycall.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.R
import com.example.mycall.data.contact.Contact

class ContactAdapter(
    private val contactList: List<Contact>,
    private val onCallClick: (Contact) -> Unit,
    private val onFavoriteClick: (Contact) -> Unit
) : RecyclerView.Adapter<ContactAdapter.ContactViewHolder>() {

    class ContactViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val textContactName: TextView = itemView.findViewById(R.id.text_contact_name)
        val buttonCallContact: ImageButton = itemView.findViewById(R.id.button_call_contact)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ContactViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_contact, parent, false)
        return ContactViewHolder(view)
    }

    override fun onBindViewHolder(holder: ContactViewHolder, position: Int) {
        val contact = contactList[position]
        
        // Hiển thị tên liên lạc
        holder.textContactName.text = contact.displayName
        
        // Thiết lập click listener cho nút gọi
        holder.buttonCallContact.setOnClickListener {
            onCallClick(contact)
        }
        
        // Click vào item để gọi (giống như trong ảnh)
        holder.itemView.setOnClickListener {
            onCallClick(contact)
        }
    }

    override fun getItemCount(): Int = contactList.size
}
