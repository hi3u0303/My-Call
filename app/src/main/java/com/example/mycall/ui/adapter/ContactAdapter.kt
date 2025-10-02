package com.example.mycall.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.R
import com.example.mycall.data.contact.Contact

class ContactAdapter(
    private val contactList: List<Contact>,
    private val onCallClick: (Contact) -> Unit,
    private val onFavoriteClick: (Contact) -> Unit,
    private val onContactClick: (Contact) -> Unit,
    private val onContactLongClick: (Contact, android.view.View) -> Unit
) : RecyclerView.Adapter<ContactAdapter.ContactViewHolder>() {

    class ContactViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val textContactName: TextView = itemView.findViewById(R.id.text_contact_name)
        val textFavoriteStatus: ImageView = itemView.findViewById(R.id.text_favorite_status)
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
        
        // Hiển thị trạng thái favorite
        if (contact.isFavorite) {
            holder.textFavoriteStatus.visibility = View.VISIBLE
        } else {
            holder.textFavoriteStatus.visibility = View.GONE
        }
        
        // Click vào favorite icon để toggle favorite
        holder.textFavoriteStatus.setOnClickListener {
            // Immediate visual feedback với animation nhẹ
            holder.textFavoriteStatus.animate()
                .scaleX(0.8f)
                .scaleY(0.8f)
                .setDuration(100)
                .withEndAction {
                    holder.textFavoriteStatus.animate()
                        .scaleX(1.0f)
                        .scaleY(1.0f)
                        .setDuration(100)
                        .start()
                }
                .start()
            
            onFavoriteClick(contact)
        }
        
        // Click vào item để xem chi tiết
        holder.itemView.setOnClickListener {
            onContactClick(contact)
        }
        
        // Long click để hiển thị context menu
        holder.itemView.setOnLongClickListener {
            // Không làm nổi item khi long-press: clear pressed/ripple ngay lập tức
            holder.itemView.isPressed = false
            holder.itemView.refreshDrawableState()
            holder.itemView.jumpDrawablesToCurrentState()
            onContactLongClick(contact, holder.itemView)
            true
        }
    }

    override fun getItemCount(): Int = contactList.size
}
