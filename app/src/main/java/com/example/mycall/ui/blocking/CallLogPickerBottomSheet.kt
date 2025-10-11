package com.example.mycall.ui.blocking

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.R
import com.example.mycall.ui.recents.CallLogEntry
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

/**
 * Bottom Sheet để chọn call log để block
 * Hiển thị danh sách cuộc gọi gần đây với avatar, tên và số điện thoại
 */
class CallLogPickerBottomSheet(
    private val callLogs: List<CallLogEntry>,
    private val onCallLogSelected: (CallLogEntry) -> Unit
) : BottomSheetDialogFragment() {

    private lateinit var editTextSearch: EditText
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyStateLayout: View
    private lateinit var adapter: CallLogPickerAdapter
    
    private var filteredCallLogs = mutableListOf<CallLogEntry>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.bottom_sheet_call_log_picker, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Set minimum height to 80% of screen
        setupMinimumHeight(view)
        
        // Setup BottomSheet behavior to occupy 80% of screen
        setupBottomSheetBehavior()
        
        editTextSearch = view.findViewById(R.id.edit_text_search)
        recyclerView = view.findViewById(R.id.recycler_call_logs)
        emptyStateLayout = view.findViewById(R.id.empty_state_layout)
        
        setupRecyclerView()
        setupSearch()
        
        // Load initial data - deduplicate by phone number
        val uniqueCallLogs = deduplicateCallLogs(callLogs)
        filteredCallLogs.addAll(uniqueCallLogs)
        adapter.notifyDataSetChanged()
        updateEmptyView()
    }
    
    private fun setupMinimumHeight(view: View) {
        val displayMetrics = resources.displayMetrics
        val screenHeight = displayMetrics.heightPixels
        val minHeight = (screenHeight * 0.8).toInt() // 80% of screen height
        
        val rootLayout = view.findViewById<View>(R.id.bottom_sheet_root)
        rootLayout.minimumHeight = minHeight
    }
    
    private fun setupBottomSheetBehavior() {
        dialog?.setOnShowListener { dialogInterface ->
            val bottomSheetDialog = dialogInterface as? BottomSheetDialog
            val bottomSheet = bottomSheetDialog?.findViewById<View>(
                com.google.android.material.R.id.design_bottom_sheet
            )
            
            bottomSheet?.let { sheet ->
                val behavior = BottomSheetBehavior.from(sheet)
                
                // Calculate 80% of screen height
                val displayMetrics = resources.displayMetrics
                val screenHeight = displayMetrics.heightPixels
                val peekHeight = (screenHeight * 0.8).toInt()
                
                // Configure behavior
                behavior.peekHeight = peekHeight
                behavior.state = BottomSheetBehavior.STATE_EXPANDED
                behavior.isDraggable = true
                behavior.skipCollapsed = false
                
                // Set max height
                sheet.layoutParams?.height = peekHeight
                sheet.requestLayout()
            }
        }
    }

    private fun setupRecyclerView() {
        adapter = CallLogPickerAdapter(filteredCallLogs) { callLog ->
            onCallLogSelected(callLog)
            dismiss()
        }
        
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter
    }

    private fun setupSearch() {
        editTextSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterCallLogs(s.toString())
            }
            
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun filterCallLogs(query: String) {
        filteredCallLogs.clear()
        
        val uniqueCallLogs = deduplicateCallLogs(callLogs)
        
        if (query.isEmpty()) {
            filteredCallLogs.addAll(uniqueCallLogs)
        } else {
            val lowercaseQuery = query.lowercase()
            filteredCallLogs.addAll(
                uniqueCallLogs.filter { callLog ->
                    val displayName = callLog.displayName ?: callLog.phoneNumber
                    displayName.lowercase().contains(lowercaseQuery) ||
                    callLog.phoneNumber.contains(query)
                }
            )
        }
        
        adapter.notifyDataSetChanged()
        updateEmptyView()
    }

    private fun updateEmptyView() {
        if (filteredCallLogs.isEmpty()) {
            emptyStateLayout.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE
        } else {
            emptyStateLayout.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
        }
    }
    
    /**
     * Deduplicate call logs by phone number - only keep the most recent call per number
     */
    private fun deduplicateCallLogs(callLogs: List<CallLogEntry>): List<CallLogEntry> {
        val uniqueMap = mutableMapOf<String, CallLogEntry>()
        
        for (callLog in callLogs) {
            val phoneNumber = callLog.phoneNumber
            val existing = uniqueMap[phoneNumber]
            
            // Keep only the most recent call (highest date)
            if (existing == null || callLog.date > existing.date) {
                uniqueMap[phoneNumber] = callLog
            }
        }
        
        // Return sorted by date (most recent first)
        return uniqueMap.values.sortedByDescending { it.date }
    }

    companion object {
        const val TAG = "CallLogPickerBottomSheet"
    }
}

