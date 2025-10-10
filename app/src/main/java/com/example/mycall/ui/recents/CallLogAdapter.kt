package com.example.mycall.ui.recents

import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.imageview.ShapeableImageView
// No longer using SwipeRevealLayout
import com.example.mycall.R
import com.example.mycall.utils.AvatarHelper
import java.text.SimpleDateFormat
import java.util.*

class CallLogAdapter(
    private var callLogs: List<CallLogEntry>,
    private val onItemClick: (CallLogEntry) -> Unit,
    private val onInfoClick: (CallLogEntry) -> Unit,
    private val onDeleteClick: (CallLogEntry) -> Unit
) : RecyclerView.Adapter<CallLogAdapter.CallLogViewHolder>() {

    private var isEditMode = false
    private lateinit var avatarHelper: AvatarHelper

    private val dateFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dateFormatWithDate = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    class CallLogViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val backgroundLayout: View = itemView.findViewById(R.id.background_layout)
        val foregroundLayout: View = itemView.findViewById(R.id.foreground_layout)
        val btnDeleteSwipe: ImageView = itemView.findViewById(R.id.btn_delete_swipe)
        val iconDelete: ImageView = itemView.findViewById(R.id.icon_delete)
        val avatar: ShapeableImageView = itemView.findViewById(R.id.avatar)
        val contactName: TextView = itemView.findViewById(R.id.contact_name)
        val phoneNumber: TextView = itemView.findViewById(R.id.phone_number)
        val location: TextView = itemView.findViewById(R.id.location)
        val callTypeIcon: ImageView = itemView.findViewById(R.id.call_type_icon)
        val callTime: TextView = itemView.findViewById(R.id.call_time)
        val btnInfo: ImageView = itemView.findViewById(R.id.btn_info)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CallLogViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_call_log, parent, false)
        
        // Khởi tạo AvatarHelper nếu chưa có
        if (!::avatarHelper.isInitialized) {
            avatarHelper = AvatarHelper(parent.context)
        }
        
        return CallLogViewHolder(view)
    }

    override fun onBindViewHolder(holder: CallLogViewHolder, position: Int) {
        val callLog = callLogs[position]
        
        // CRITICAL: Reset item state to prevent background layer bleeding to other items
        resetItemToInitialState(holder)
        
        // Handle edit mode - hiển thị icon xóa
        holder.iconDelete.visibility = if (isEditMode) View.VISIBLE else View.GONE
        
        // Set delete icon click listener
        holder.iconDelete.setOnClickListener {
            onDeleteClick(callLog)
        }
        
        // Set swipe delete button click listener
        holder.btnDeleteSwipe.setOnClickListener {
            onDeleteClick(callLog)
        }
        
        // Logic hiển thị theo yêu cầu:
        // - Số lạ (không có trong danh bạ): chỉ hiển thị số điện thoại, avatar mặc định
        // - Số có trong danh bạ: hiển thị tên liên hệ, ẩn số điện thoại, avatar từ ảnh contact hoặc chữ cái đầu
        if (callLog.displayName.isNullOrEmpty()) {
            // Số lạ - chỉ hiển thị số điện thoại
            holder.contactName.text = callLog.phoneNumber
            holder.contactName.setTextColor(holder.itemView.context.getColor(android.R.color.black))
            holder.phoneNumber.visibility = View.GONE
            holder.location.visibility = View.VISIBLE // Hiển thị location cho số lạ
            
            // Avatar mặc định cho số lạ
            holder.avatar.setImageResource(R.drawable.ic_person)
        } else {
            // Số có trong danh bạ - hiển thị tên liên hệ
            holder.contactName.text = callLog.displayName
            holder.contactName.setTextColor(holder.itemView.context.getColor(android.R.color.black))
            holder.phoneNumber.visibility = View.GONE
            holder.location.visibility = View.VISIBLE // Hiển thị location cho số có trong danh bạ
            
            // Avatar: ưu tiên ảnh contact từ database, fallback sang chữ cái đầu
            // Logic giống với ContactDetailActivity
            avatarHelper.setupAvatar(holder.avatar, callLog.displayName, callLog.photoUri)
        }

        // Set call type icon và location logic
        when (callLog.callType) {
            RecentsHelper.CALL_TYPE_OUTGOING -> {
                // Cuộc gọi đi - hiển thị icon thay vì location
                holder.callTypeIcon.setImageResource(R.drawable.ic_call_recents)
                holder.callTypeIcon.visibility = View.VISIBLE
                holder.location.visibility = View.GONE
            }
            RecentsHelper.CALL_TYPE_INCOMING -> {
                // Cuộc gọi đến - hiển thị location, ẩn icon
                holder.callTypeIcon.visibility = View.GONE
                holder.location.visibility = View.VISIBLE
            }
            RecentsHelper.CALL_TYPE_MISSED -> {
                // Cuộc gọi nhỡ - hiển thị location, ẩn icon, màu đỏ
                holder.callTypeIcon.visibility = View.GONE
                holder.location.visibility = View.VISIBLE
                holder.contactName.setTextColor(holder.itemView.context.getColor(android.R.color.holo_red_dark))
            }
            RecentsHelper.CALL_TYPE_REJECTED -> {
                // Cuộc gọi bị từ chối - hiển thị location, ẩn icon, màu đỏ
                holder.callTypeIcon.visibility = View.GONE
                holder.location.visibility = View.VISIBLE
                holder.contactName.setTextColor(holder.itemView.context.getColor(android.R.color.holo_red_dark))
            }
        }

        // Set call time
        val callDate = Date(callLog.date)
        val now = Date()
        val diffInDays = (now.time - callDate.time) / (1000 * 60 * 60 * 24)
        
        holder.callTime.text = if (diffInDays < 1) {
            dateFormat.format(callDate)
        } else {
            dateFormatWithDate.format(callDate)
        }

        // Set click listeners
        holder.itemView.setOnClickListener {
            if (isEditMode) {
                // Trong edit mode, hiển thị dialog xác nhận xóa
                onDeleteClick(callLog)
            } else {
                // Normal mode, make call
                onItemClick(callLog)
            }
        }
        
        // Set long press listener for delete confirmation
        holder.itemView.setOnLongClickListener {
            if (!isEditMode) {
                // Provide haptic feedback
                holder.itemView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                
                // Long press to show delete confirmation dialog
                onDeleteClick(callLog)
                true // Consume the long press event
            } else {
                false // Don't consume in edit mode
            }
        }
        
        holder.btnInfo.setOnClickListener {
            if (!isEditMode) {
                onInfoClick(callLog)
            }
        }
    }

    override fun getItemCount(): Int = callLogs.size

    fun updateCallLogs(newCallLogs: List<CallLogEntry>) {
        callLogs = newCallLogs
        notifyDataSetChanged()
    }
    
    fun setEditMode(editMode: Boolean) {
        isEditMode = editMode
        notifyDataSetChanged()
    }
    
    fun getCallLogs(): List<CallLogEntry> = callLogs
    
    /**
     * Reset item to initial state (hide background, reset foreground position)
     */
    fun resetItemToInitialState(viewHolder: RecyclerView.ViewHolder) {
        val foregroundView = viewHolder.itemView.findViewById<android.view.View>(R.id.foreground_layout)
        val backgroundView = viewHolder.itemView.findViewById<android.view.View>(R.id.background_layout)
        
        // Reset foreground view completely
        foregroundView?.let {
            it.translationX = 0f
            it.alpha = 1.0f
            it.scaleX = 1.0f
            it.scaleY = 1.0f
            // Reset elevation
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                it.elevation = 0f
            }
        }
        
        // Reset background view completely
        backgroundView?.let {
            it.visibility = android.view.View.GONE
            it.alpha = 0f
            it.translationX = 0f
            it.scaleX = 1.0f
            it.scaleY = 1.0f
            
            // Reset delete icon scale and alpha
            val deleteIcon = it.findViewById<android.view.View>(R.id.btn_delete_swipe)
            deleteIcon?.let { icon ->
                icon.scaleX = 1f
                icon.scaleY = 1f
                icon.alpha = 1f
            }
        }
    }
}
