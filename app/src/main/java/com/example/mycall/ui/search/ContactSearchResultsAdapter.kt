package com.example.mycall.ui.search

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.R
import com.example.mycall.data.contact.ContactSearchResult
import com.example.mycall.utils.AvatarHelper

class ContactSearchResultsAdapter(
    private val onCallClick: (ContactSearchResult) -> Unit
) : RecyclerView.Adapter<ContactSearchResultsAdapter.ContactViewHolder>() {

    private var contacts = listOf<ContactSearchResult>()
    private var searchQuery = ""
    private lateinit var avatarHelper: AvatarHelper

    fun updateContacts(newContacts: List<ContactSearchResult>, query: String = "") {
        contacts = newContacts
        searchQuery = query
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ContactViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_contact_search_result, parent, false)
        
        // Khởi tạo AvatarHelper nếu chưa có
        if (!::avatarHelper.isInitialized) {
            avatarHelper = AvatarHelper(parent.context)
        }
        
        return ContactViewHolder(view)
    }

    override fun onBindViewHolder(holder: ContactViewHolder, position: Int) {
        val contact = contacts[position]
        holder.bind(contact)
    }

    override fun getItemCount(): Int = contacts.size

    inner class ContactViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val imgContactIcon: ImageView = itemView.findViewById(R.id.img_contact_icon)
        private val textContactName: TextView = itemView.findViewById(R.id.text_contact_name)
        private val textContactNumber: TextView = itemView.findViewById(R.id.text_contact_number)

        fun bind(contact: ContactSearchResult) {
            textContactName.text = contact.displayName
            
            // Làm đậm phần số điện thoại trùng khớp
            val highlightedNumber = highlightPhoneNumber(contact.phoneNumber, searchQuery)
            textContactNumber.text = highlightedNumber
            
            // Set avatar
            avatarHelper.setupAvatar(imgContactIcon, contact.displayName, contact.photoUri)

            // Set click listener - thực hiện cuộc gọi khi click vào item
            itemView.setOnClickListener {
                onCallClick(contact)
            }
        }
        
        /**
         * Đổi màu phần số điện thoại trùng khớp với số đang tìm kiếm
         * - Dark mode: màu trắng
         * - Light mode: màu đen
         */
        private fun highlightPhoneNumber(fullNumber: String, searchQuery: String): CharSequence {
            if (searchQuery.isEmpty()) return fullNumber
            
            val spannableString = android.text.SpannableString(fullNumber)
            val searchQueryLower = searchQuery.lowercase()
            val fullNumberLower = fullNumber.lowercase()
            
            // Kiểm tra dark mode
            val isDarkMode = (itemView.context.resources.configuration.uiMode and 
                android.content.res.Configuration.UI_MODE_NIGHT_MASK) == 
                android.content.res.Configuration.UI_MODE_NIGHT_YES
            
            // Chọn màu phù hợp: trắng cho dark mode, đen cho light mode
            val highlightColor = if (isDarkMode) {
                android.graphics.Color.WHITE
            } else {
                android.graphics.Color.BLACK
            }
            
            // Tìm vị trí của search query trong số điện thoại
            val startIndex = fullNumberLower.indexOf(searchQueryLower)
            if (startIndex != -1) {
                val endIndex = startIndex + searchQuery.length
                spannableString.setSpan(
                    android.text.style.ForegroundColorSpan(highlightColor),
                    startIndex,
                    endIndex,
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            
            return spannableString
        }
    }
}
