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
import com.example.mycall.ui.adapter.SIMAdapter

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
        val adapter = SIMAdapter(simList, { sim ->
            onSIMSelected(sim)
            dismiss()
        }, isSelectionMode = true)
        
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

