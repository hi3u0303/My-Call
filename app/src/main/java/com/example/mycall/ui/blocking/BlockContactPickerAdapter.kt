package com.example.mycall.ui.blocking

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.R
import com.example.mycall.data.contact.Contact
import com.example.mycall.utils.AvatarHelper

/**
 * Adapter cho Bottom Sheet chọn contact để block
 * Hiển thị avatar, tên và số điện thoại
 */
class BlockContactPickerAdapter(
    private val contacts: List<Contact>,
    private val onContactClick: (Contact) -> Unit
) : RecyclerView.Adapter<BlockContactPickerAdapter.ViewHolder>() {

    private lateinit var avatarHelper: AvatarHelper

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageAvatar: ImageView = itemView.findViewById(R.id.image_avatar)
        val textContactName: TextView = itemView.findViewById(R.id.text_contact_name)
        val textPhoneNumber: TextView = itemView.findViewById(R.id.text_phone_number)
        val imageFavoriteStatus: ImageView = itemView.findViewById(R.id.image_favorite_status)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_block_contact_picker, parent, false)
        
        // Initialize AvatarHelper if not yet initialized
        if (!::avatarHelper.isInitialized) {
            avatarHelper = AvatarHelper(parent.context)
        }
        
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val contact = contacts[position]
        
        // Set contact name
        holder.textContactName.text = contact.displayName
        
        // Set phone number
        holder.textPhoneNumber.text = contact.phoneNumber
        
        // Setup avatar
        avatarHelper.setupAvatar(holder.imageAvatar, contact)
        
        // Show favorite indicator
        if (contact.isFavorite) {
            holder.imageFavoriteStatus.visibility = View.VISIBLE
        } else {
            holder.imageFavoriteStatus.visibility = View.GONE
        }
        
        // Handle click
        holder.itemView.setOnClickListener {
            onContactClick(contact)
        }
    }

    override fun getItemCount(): Int = contacts.size
}

