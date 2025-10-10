package com.example.mycall.ui.contacts

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.R
import com.example.mycall.data.sim.SIMAccount
import com.example.mycall.ui.adapter.SIMAdapter
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class SIMSelectionDialog(
    private val simList: List<SIMAccount>,
    private val onSIMSelected: (SIMAccount) -> Unit
) : BottomSheetDialogFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.dialog_sim_selection, container, false)
        
        // Setup RecyclerView
        val recyclerView = view.findViewById<RecyclerView>(R.id.recycler_sim_selection)
        val adapter = SIMAdapter(simList, { sim ->
            onSIMSelected(sim)
            dismiss()
        }, isSelectionMode = true)
        
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = adapter
        
        // Setup Cancel button
        val cancelButton = view.findViewById<Button>(R.id.button_cancel)
        cancelButton.setOnClickListener {
            dismiss()
        }
        
        return view
    }
}

