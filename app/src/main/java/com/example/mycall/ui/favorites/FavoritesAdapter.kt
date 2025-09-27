package com.example.mycall.ui.favorites

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.R
import com.example.mycall.data.contact.Contact
import com.example.mycall.utils.AvatarUtils

class FavoritesAdapter(
    private var favorites: List<Contact>,
    private val onCallClick: (Contact) -> Unit,
    private val onInfoClick: (Contact) -> Unit,
    private val onRemoveFavoriteClick: (Contact) -> Unit
) : RecyclerView.Adapter<FavoritesAdapter.FavoriteViewHolder>() {

    class FavoriteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageAvatar: ImageView = itemView.findViewById(R.id.image_avatar)
        val textContactName: TextView = itemView.findViewById(R.id.text_contact_name)
        val textPhoneNumber: TextView = itemView.findViewById(R.id.text_phone_number)
        val buttonCall: ImageView = itemView.findViewById(R.id.button_call)
        val buttonInfo: ImageView = itemView.findViewById(R.id.button_info)
        val buttonRemoveFavorite: ImageView = itemView.findViewById(R.id.button_remove_favorite)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FavoriteViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_favorite, parent, false)
        return FavoriteViewHolder(view)
    }

    override fun onBindViewHolder(holder: FavoriteViewHolder, position: Int) {
        val contact = favorites[position]
        
        // Set contact info
        holder.textContactName.text = contact.displayName
        holder.textPhoneNumber.text = contact.phoneNumber
        
        // Set avatar with initials
        AvatarUtils.setSmallAvatarWithInitials(holder.imageAvatar, contact.displayName, 48)
        
        // Set click listeners
        holder.buttonCall.setOnClickListener {
            onCallClick(contact)
        }
        
        holder.buttonInfo.setOnClickListener {
            onInfoClick(contact)
        }
        
        holder.buttonRemoveFavorite.setOnClickListener {
            onRemoveFavoriteClick(contact)
        }
        
        // Set click listener for the entire item
        holder.itemView.setOnClickListener {
            onInfoClick(contact)
        }
    }

    override fun getItemCount(): Int = favorites.size

    fun updateFavorites(newFavorites: List<Contact>) {
        favorites = newFavorites
        notifyDataSetChanged()
    }
}
