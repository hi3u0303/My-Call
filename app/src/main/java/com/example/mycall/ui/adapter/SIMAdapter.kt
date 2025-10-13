package com.example.mycall.ui.adapter

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.R
import com.example.mycall.data.sim.SIMAccount

class SIMAdapter(
    private val simList: List<SIMAccount>,
    private val onSimClick: (SIMAccount) -> Unit,
    private val isSelectionMode: Boolean = false
) : RecyclerView.Adapter<SIMAdapter.SIMViewHolder>() {

    class SIMViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val textSimName: TextView = itemView.findViewById(R.id.text_sim_name)
        val textCarrierName: TextView = itemView.findViewById(R.id.text_carrier_name)
        val textPhoneNumber: TextView = itemView.findViewById(R.id.text_phone_number)
        val textSimStatus: TextView = itemView.findViewById(R.id.text_sim_status)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SIMViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_sim_unified, parent, false)
        return SIMViewHolder(view)
    }

    override fun onBindViewHolder(holder: SIMViewHolder, position: Int) {
        val sim = simList[position]
        
        holder.textSimName.text = sim.displayName
        holder.textPhoneNumber.text = sim.phoneNumber ?: ""
        Log.d("phone_tag", "onBindViewHolder: ${sim.phoneNumber}")
        
        if (isSelectionMode) {
            // Chế độ selection - ẩn carrier name và status
            holder.textCarrierName.visibility = View.GONE
            holder.textSimStatus.visibility = View.GONE
            

        } else {
            // Chế độ card - hiển thị đầy đủ thông tin
            holder.textCarrierName.visibility = View.VISIBLE
            holder.textSimStatus.visibility = View.VISIBLE
            
            holder.textCarrierName.text = sim.carrierName
            
            if (sim.isActive) {
                holder.textSimStatus.text = "Active"
                holder.textSimStatus.setTextColor(holder.itemView.context.getColor(android.R.color.holo_green_dark))
            } else {
                holder.textSimStatus.text = "InActive"
                holder.textSimStatus.setTextColor(holder.itemView.context.getColor(android.R.color.holo_red_dark))
            }
        }
        
        holder.itemView.setOnClickListener {
            onSimClick(sim)
        }
    }

    override fun getItemCount(): Int = simList.size
}
