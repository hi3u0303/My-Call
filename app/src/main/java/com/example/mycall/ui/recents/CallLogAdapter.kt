package com.example.mycall.ui.recents

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.R
import com.example.mycall.call.CallLogEntry
import com.example.mycall.call.RecentsHelper
import com.example.mycall.utils.AvatarUtils
import java.text.SimpleDateFormat
import java.util.*

class CallLogAdapter(
    private var callLogs: List<CallLogEntry>,
    private val onItemClick: (CallLogEntry) -> Unit,
    private val onInfoClick: (CallLogEntry) -> Unit
) : RecyclerView.Adapter<CallLogAdapter.CallLogViewHolder>() {

    private val dateFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dateFormatWithDate = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    class CallLogViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val avatar: ImageView = itemView.findViewById(R.id.avatar)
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
        return CallLogViewHolder(view)
    }

    override fun onBindViewHolder(holder: CallLogViewHolder, position: Int) {
        val callLog = callLogs[position]
        
        // Set contact name or phone number
        if (callLog.displayName.isNullOrEmpty()) {
            holder.contactName.text = callLog.phoneNumber
            holder.contactName.setTextColor(holder.itemView.context.getColor(android.R.color.holo_red_dark))
            holder.phoneNumber.visibility = View.GONE
        } else {
            holder.contactName.text = callLog.displayName
            holder.contactName.setTextColor(holder.itemView.context.getColor(android.R.color.black))
            holder.phoneNumber.text = callLog.phoneNumber
            holder.phoneNumber.visibility = View.VISIBLE
        }

        // Set location (always Vietnam for now)
        holder.location.text = "Vietnam"

        // Set call type icon
        when (callLog.callType) {
            RecentsHelper.CALL_TYPE_OUTGOING -> {
                holder.callTypeIcon.setImageResource(R.drawable.ic_call_outgoing)
                holder.callTypeIcon.visibility = View.VISIBLE
            }
            RecentsHelper.CALL_TYPE_INCOMING -> {
                holder.callTypeIcon.visibility = View.GONE
            }
            RecentsHelper.CALL_TYPE_MISSED -> {
                holder.callTypeIcon.visibility = View.GONE
                holder.contactName.setTextColor(holder.itemView.context.getColor(android.R.color.holo_red_dark))
            }
            RecentsHelper.CALL_TYPE_REJECTED -> {
                holder.callTypeIcon.visibility = View.GONE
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

        // Set avatar with initials
        val displayName = callLog.displayName ?: callLog.phoneNumber
        AvatarUtils.setSmallAvatarWithInitials(holder.avatar, displayName, 48)

        // Set click listeners
        holder.itemView.setOnClickListener {
            onItemClick(callLog)
        }
        
        holder.btnInfo.setOnClickListener {
            onInfoClick(callLog)
        }
    }

    override fun getItemCount(): Int = callLogs.size

    fun updateCallLogs(newCallLogs: List<CallLogEntry>) {
        callLogs = newCallLogs
        notifyDataSetChanged()
    }
}
