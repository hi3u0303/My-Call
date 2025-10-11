package com.example.mycall.ui.blocking

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.R
import com.example.mycall.ui.recents.CallLogEntry
import com.example.mycall.utils.AvatarHelper

/**
 * Adapter cho Bottom Sheet chọn call log để block
 * Hiển thị avatar, tên contact và số điện thoại
 */
class CallLogPickerAdapter(
    private val callLogs: List<CallLogEntry>,
    private val onCallLogClick: (CallLogEntry) -> Unit
) : RecyclerView.Adapter<CallLogPickerAdapter.ViewHolder>() {

    private lateinit var avatarHelper: AvatarHelper

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageAvatar: ImageView = itemView.findViewById(R.id.image_avatar)
        val textContactName: TextView = itemView.findViewById(R.id.text_contact_name)
        val textPhoneNumber: TextView = itemView.findViewById(R.id.text_phone_number)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_call_log_picker, parent, false)
        
        // Initialize AvatarHelper if not yet initialized
        if (!::avatarHelper.isInitialized) {
            avatarHelper = AvatarHelper(parent.context)
        }
        
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val callLog = callLogs[position]
        
        // Set contact name (hoặc phone number nếu không có tên)
        val displayName = callLog.displayName?.takeIf { it.isNotEmpty() } ?: callLog.phoneNumber
        holder.textContactName.text = displayName
        
        // Set phone number
        holder.textPhoneNumber.text = callLog.phoneNumber
        
        // Setup avatar - sử dụng photoUri từ callLog
        avatarHelper.setupAvatar(holder.imageAvatar, displayName, callLog.photoUri)
        
        // Handle click
        holder.itemView.setOnClickListener {
            onCallLogClick(callLog)
        }
    }

    override fun getItemCount(): Int = callLogs.size
}

