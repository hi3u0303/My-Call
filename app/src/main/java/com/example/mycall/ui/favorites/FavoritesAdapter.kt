package com.example.mycall.ui.favorites

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.imageview.ShapeableImageView
import com.example.mycall.R
import com.example.mycall.data.contact.Contact
import com.example.mycall.utils.AvatarHelper

class FavoritesAdapter(
    private var favorites: List<Contact>,
    private val onInfoClick: (Contact) -> Unit,
    private val onRemoveFavoriteClick: (Contact) -> Unit,
    private val onContactLongClick: (Contact, View) -> Unit,
    private val onDeleteClick: (Contact) -> Unit
) : RecyclerView.Adapter<FavoritesAdapter.FavoriteViewHolder>() {
    
    private lateinit var avatarHelper: AvatarHelper
    private var isEditMode = false

    class FavoriteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val iconDelete: ImageView = itemView.findViewById(R.id.icon_delete)
        val imageAvatar: ImageView = itemView.findViewById(R.id.image_avatar)
        val textContactName: TextView = itemView.findViewById(R.id.text_contact_name)
        val textPhoneNumber: TextView = itemView.findViewById(R.id.text_phone_number)
        val iconFavorite: ImageView = itemView.findViewById(R.id.icon_favorite)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FavoriteViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_favorite, parent, false)
        
        // Khởi tạo AvatarHelper nếu chưa có
        if (!::avatarHelper.isInitialized) {
            avatarHelper = AvatarHelper(parent.context)
        }
        
        return FavoriteViewHolder(view)
    }

    override fun onBindViewHolder(holder: FavoriteViewHolder, position: Int) {
        val contact = favorites[position]
        
        // Set contact info
        holder.textContactName.text = contact.displayName
        holder.textPhoneNumber.text = contact.phoneNumber
        
        // Set avatar with initials
        avatarHelper.setupAvatar(holder.imageAvatar, contact)
        
        // Handle edit mode - show/hide delete icon before avatar
        holder.iconDelete.visibility = if (isEditMode) View.VISIBLE else View.GONE
        
        // Set delete icon click listener
        holder.iconDelete.setOnClickListener {
            onDeleteClick(contact)
        }
        
        if (isEditMode) {
            // In edit mode: clicking item also triggers delete
            holder.itemView.setOnClickListener {
                onDeleteClick(contact)
            }
            // Disable long click in edit mode
            holder.itemView.setOnLongClickListener(null)
        } else {
            // Normal mode behavior
            // Set click listener for favorite icon to remove from favorites
            holder.iconFavorite.setOnClickListener {
                onRemoveFavoriteClick(contact)
            }
            
            // Set click listener for the entire item to show contact info
            holder.itemView.setOnClickListener {
                onInfoClick(contact)
            }
            
            // Set long click listener for the entire item to show context menu
            holder.itemView.setOnLongClickListener {
                onContactLongClick(contact, holder.itemView)
                true // Return true to consume the long click event
            }
        }
    }

    override fun getItemCount(): Int = favorites.size

    fun updateFavorites(newFavorites: List<Contact>) {
        favorites = newFavorites
        notifyDataSetChanged()
    }
    
    fun getFavorites(): List<Contact> {
        return favorites
    }
    
    fun setEditMode(editMode: Boolean) {
        isEditMode = editMode
        notifyDataSetChanged()
    }
}
