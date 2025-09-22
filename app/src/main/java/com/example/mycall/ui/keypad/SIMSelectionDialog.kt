package com.example.mycall.ui.keypad

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.R
import com.example.mycall.data.sim.SIMAccount

class SIMSelectionDialog(
    private val simList: List<SIMAccount>,
    private val onSIMSelected: (SIMAccount) -> Unit
) : DialogFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.dialog_sim_selection, container, false)
        
        val recyclerView = view.findViewById<RecyclerView>(R.id.recycler_sim_selection)
        val adapter = SIMSelectionAdapter(simList) { sim ->
            onSIMSelected(sim)
            dismiss()
        }
        
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = adapter
        
        return view
    }
    
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        // dialog.setTitle("Chọn SIM để gọi") // Removed header
        return dialog
    }
}

class SIMSelectionAdapter(
    private val simList: List<SIMAccount>,
    private val onSIMClick: (SIMAccount) -> Unit
) : RecyclerView.Adapter<SIMSelectionAdapter.SIMViewHolder>() {

    class SIMViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageSimIcon: ImageView = itemView.findViewById(R.id.image_sim_icon)
        val textSimName: TextView = itemView.findViewById(R.id.text_sim_name)
        val textCarrierName: TextView = itemView.findViewById(R.id.text_carrier_name)
        val textPhoneNumber: TextView = itemView.findViewById(R.id.text_phone_number)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SIMViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_sim_selection, parent, false)
        return SIMViewHolder(view)
    }

    override fun onBindViewHolder(holder: SIMViewHolder, position: Int) {
        val sim = simList[position]
        
        holder.textSimName.text = sim.displayName
        holder.textCarrierName.text = sim.carrierName
        holder.textPhoneNumber.text = sim.phoneNumber ?: "Không có số điện thoại"
        
        holder.itemView.setOnClickListener {
            onSIMClick(sim)
        }
    }

    override fun getItemCount(): Int = simList.size
}
