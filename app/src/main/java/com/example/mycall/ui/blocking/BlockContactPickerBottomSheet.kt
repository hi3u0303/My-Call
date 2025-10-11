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
import com.example.mycall.data.contact.Contact
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

/**
 * Bottom Sheet để chọn contact để block
 * Hiển thị danh sách contact với avatar, tên và số điện thoại
 */
class BlockContactPickerBottomSheet(
    private val contacts: List<Contact>,
    private val onContactSelected: (Contact) -> Unit
) : BottomSheetDialogFragment() {

    private lateinit var editTextSearch: EditText
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyStateLayout: View
    private lateinit var adapter: BlockContactPickerAdapter
    
    private var filteredContacts = mutableListOf<Contact>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.bottom_sheet_contact_picker, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Set minimum height to 80% of screen
        setupMinimumHeight(view)
        
        // Setup BottomSheet behavior to occupy 80% of screen
        setupBottomSheetBehavior()
        
        editTextSearch = view.findViewById(R.id.edit_text_search)
        recyclerView = view.findViewById(R.id.recycler_contacts)
        emptyStateLayout = view.findViewById(R.id.empty_state_layout)
        
        setupRecyclerView()
        setupSearch()
        
        // Load initial data
        filteredContacts.addAll(contacts)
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
        adapter = BlockContactPickerAdapter(filteredContacts) { contact ->
            onContactSelected(contact)
            dismiss()
        }
        
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter
    }

    private fun setupSearch() {
        editTextSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterContacts(s.toString())
            }
            
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun filterContacts(query: String) {
        filteredContacts.clear()
        
        if (query.isEmpty()) {
            filteredContacts.addAll(contacts)
        } else {
            val lowercaseQuery = query.lowercase()
            filteredContacts.addAll(
                contacts.filter { contact ->
                    contact.displayName.lowercase().contains(lowercaseQuery) ||
                    contact.phoneNumber.contains(query)
                }
            )
        }
        
        adapter.notifyDataSetChanged()
        updateEmptyView()
    }

    private fun updateEmptyView() {
        if (filteredContacts.isEmpty()) {
            emptyStateLayout.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE
        } else {
            emptyStateLayout.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
        }
    }

    companion object {
        const val TAG = "BlockContactPickerBottomSheet"
    }
}

