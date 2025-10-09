package com.example.mycall.fake

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.TextView
import com.example.mycall.R
import com.example.mycall.data.contact.Contact
import com.example.mycall.utils.AvatarHelper

/**
 * Custom adapter cho spinner contacts sử dụng layout item_contact
 */
class ContactSpinnerAdapter(
    private val context: Context,
    private val contacts: List<Contact>
) : BaseAdapter() {
    
    private val avatarHelper = AvatarHelper(context)
    
    override fun getCount(): Int = contacts.size + 1 // +1 cho "Select Contact"
    
    override fun getItem(position: Int): Any {
        return if (position == 0) "Select Contact" else contacts[position - 1]
    }
    
    override fun getItemId(position: Int): Long = position.toLong()
    
    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        // Sử dụng layout đơn giản cho view chính của spinner
        val view = convertView ?: LayoutInflater.from(context)
            .inflate(android.R.layout.simple_spinner_item, parent, false)
        
        val textView = view.findViewById<TextView>(android.R.id.text1)
        
        if (position == 0) {
            textView.text = "Select Contact"
        } else {
            val contact = contacts[position - 1]
            textView.text = contact.displayName
        }
        
        return view
    }
    
    override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup?): View {
        // Sử dụng layout item_contact cho dropdown
        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.item_contact_spinner, parent, false)
        
        val textContactName = view.findViewById<TextView>(R.id.text_contact_name)
        val imageFavorite = view.findViewById<ImageView>(R.id.text_favorite_status)
        
        if (position == 0) {
            // Item đầu tiên là "Select Contact"
            textContactName.text = "Select Contact"
            imageFavorite.visibility = View.GONE
        } else {
            // Hiển thị thông tin contact
            val contact = contacts[position - 1]
            textContactName.text = contact.displayName
            imageFavorite.visibility = View.GONE // Ẩn favorite status trong spinner
        }
        
        return view
    }
}
