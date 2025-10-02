package com.example.mycall.ui.recents

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.TextView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.R
import com.example.mycall.databinding.FragmentRecentsBinding
import com.example.mycall.ui.contact.ContactDetailActivity
import com.example.mycall.data.sim.SIMHelper
import com.example.mycall.data.sim.SIMAccount
import com.example.mycall.ui.contacts.SIMSelectionDialog
import com.example.mycall.call.CallOutgoingManager
import android.graphics.Canvas
import kotlin.math.abs

class RecentsFragment : Fragment() {

    private var _binding: FragmentRecentsBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var viewModel: RecentsViewModel
    private lateinit var callLogAdapter: CallLogAdapter
    private lateinit var simHelper: SIMHelper
    private lateinit var callOutgoingManager: CallOutgoingManager
    private var customSwipeCallback: ItemTouchHelper.SimpleCallback? = null
    
    private val PERMISSION_REQUEST_CODE = 1001
    private var isEditMode = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        viewModel = ViewModelProvider(this)[RecentsViewModel::class.java]
        simHelper = SIMHelper(requireContext())
        callOutgoingManager = CallOutgoingManager(requireContext())
        _binding = FragmentRecentsBinding.inflate(inflater, container, false)
        val root: View = binding.root

        setupRecyclerView()
        setupClickListeners()
        setupSearchBar()
        observeViewModel()
        initializeSegmentedControl()
        
        // Check permissions
        checkPermissions()

        return root
    }
    
    private fun setupRecyclerView() {
        callLogAdapter = CallLogAdapter(
            callLogs = emptyList(),
            onItemClick = { callLog ->
                // Handle call log item click - make a call
                makeCall(callLog.phoneNumber)
            },
            onInfoClick = { callLog ->
                // Handle info button click - navigate to contact detail
                navigateToContactDetail(callLog)
            },
            onDeleteClick = { callLog ->
                // Handle delete click - show confirmation dialog
                showDeleteConfirmationDialog(callLog)
            }
        )
        
        binding.recyclerViewCallLogs.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = callLogAdapter
        }
        
        // Setup swipe-to-delete
        setupSwipeToDelete()
    }
    
    private fun setupSwipeToDelete() {
        // Tạo custom ItemTouchHelper.SimpleCallback với animation chậm hơn
        customSwipeCallback = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            
            private var swipeEnabled = true
            private var isSwipeCompleted = false
            private var currentSwipedViewHolder: RecyclerView.ViewHolder? = null
            
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                return false // Không hỗ trợ di chuyển
            }
            
            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                if (swipeEnabled) {
                    isSwipeCompleted = true
                    val position = viewHolder.bindingAdapterPosition
            val callLogs = callLogAdapter.getCallLogs()
            if (position < callLogs.size) {
                val callLog = callLogs[position]
                showDeleteConfirmationDialogFromSwipe(callLog, position, viewHolder)
                    }
                }
            }
            
            override fun getMovementFlags(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder): Int {
                return if (swipeEnabled) {
                    super.getMovementFlags(recyclerView, viewHolder)
                } else {
                    0 // Vô hiệu hóa tất cả chuyển động
                }
            }
            
            // Override để làm chậm tốc độ cần thiết để kích hoạt swipe
            override fun getSwipeEscapeVelocity(defaultValue: Float): Float {
                return defaultValue * 0.8f // Giảm tốc độ xuống 80% để animation chậm hơn
            }
            
            // Override để tăng ngưỡng swipe, người dùng phải kéo xa hơn
            override fun getSwipeThreshold(viewHolder: RecyclerView.ViewHolder): Float {
                return 0.7f // Yêu cầu kéo 70% chiều rộng item để kích hoạt delete
            }
            
            override fun onChildDraw(
                c: Canvas,
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                dX: Float,
                dY: Float,
                actionState: Int,
                isCurrentlyActive: Boolean
            ) {
                if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE) {
                    currentSwipedViewHolder = viewHolder
                    val itemView = viewHolder.itemView
                    
                    // Lấy foreground và background views
                    val foregroundView = itemView.findViewById<View>(R.id.foreground_layout)
                    val backgroundView = itemView.findViewById<View>(R.id.background_layout)
                    
                    if (foregroundView != null) {
                        // Chỉ cho phép trượt trái (dX < 0)
                        if (dX < 0) {
                            // Tính toán giới hạn trượt - cho phép trượt nhiều hơn để UX tốt hơn
                            val swipeLimit = itemView.width * 0.20f // 20% chiều rộng item
                            val clampedDx = kotlin.math.max(dX, -swipeLimit)
                            
                            // Áp dụng hàm easing để animation mượt hơn và chậm hơn
                            val progress = abs(clampedDx) / swipeLimit
                            val easedProgress = easeOutCubic(progress) // Sử dụng easing chậm hơn
                            val finalDx = -easedProgress * swipeLimit
                            
                            // Di chuyển foreground view với animation chậm
                            foregroundView.translationX = finalDx
                            
                            // Hiển thị background với hiệu ứng fade-in chậm
                            backgroundView?.let { bg ->
                                bg.visibility = View.VISIBLE
                                // Fade in background chậm hơn khi user trượt
                                bg.alpha = (progress * 1.0f).coerceIn(0f, 1f)
                                
                                // Hiệu ứng scale cho delete icon
                                val deleteIcon = bg.findViewById<View>(R.id.btn_delete_swipe)
                                deleteIcon?.let { icon ->
                                    val scale = 0.7f + (progress * 0.4f) // Scale từ 0.7 đến 1.1
                                    icon.scaleX = scale
                                    icon.scaleY = scale
                                }
                            }
                            
                            // Thêm hiệu ứng visual feedback cho foreground
                            val alpha = 1.0f - (progress * 0.3f) // Fade nhiều hơn
                            foregroundView.alpha = alpha.coerceIn(0.7f, 1.0f)
                            
                            // Thêm hiệu ứng scale nhẹ để tạo độ sâu
                            val scale = 1.0f - (progress * 0.03f) // Scale down nhẹ hơn
                            foregroundView.scaleY = scale.coerceIn(0.97f, 1.0f)
                            
                            // Thêm hiệu ứng elevation
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                                foregroundView.elevation = progress * 12f // Max 12dp elevation
                            }
                        } else {
                            // Reset về vị trí ban đầu nếu trượt phải
                            foregroundView.translationX = 0f
                            foregroundView.alpha = 1.0f
                            foregroundView.scaleY = 1.0f
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                                foregroundView.elevation = 0f
                            }
                            backgroundView?.visibility = View.GONE
                        }
                    }
                } else {
                    super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
                }
            }
            
            // Hàm easing chậm hơn để animation mượt mà
            private fun easeOutCubic(t: Float): Float {
                val f = t - 1f
                return f * f * f + 1f
            }
            
            override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
                super.clearView(recyclerView, viewHolder)
                
                // Chỉ reset nếu swipe bị hủy (không hoàn thành)
                if (!isSwipeCompleted && currentSwipedViewHolder == viewHolder) {
                    val foregroundView = viewHolder.itemView.findViewById<View>(R.id.foreground_layout)
                    val backgroundView = viewHolder.itemView.findViewById<View>(R.id.background_layout)
                    
                    foregroundView?.let { fg ->
                        // Animate trở lại vị trí ban đầu một cách mượt mà với tất cả hiệu ứng
                        fg.animate()
                            .translationX(0f)
                            .alpha(1.0f)
                            .scaleY(1.0f)
                            .setDuration(500) // Animation chậm hơn để người dùng thấy rõ
                            .setInterpolator(android.view.animation.DecelerateInterpolator(3.0f))
                            .withStartAction {
                                // Reset elevation ngay lập tức
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                                    fg.elevation = 0f
                                }
                            }
                            .withEndAction {
                                // Đảm bảo background được ẩn sau animation
                                backgroundView?.visibility = View.GONE
                                backgroundView?.alpha = 0f
                                
                                // Reset delete icon scale
                                val deleteIcon = backgroundView?.findViewById<View>(R.id.btn_delete_swipe)
                                deleteIcon?.let { icon ->
                                    icon.scaleX = 1f
                                    icon.scaleY = 1f
                                }
                            }
                            .start()
                    }
                    
                    // Animate background fade out
                    backgroundView?.let { bg ->
                        bg.animate()
                            .alpha(0f)
                            .setDuration(400) // Chậm hơn để mượt mà
                            .withEndAction {
                                bg.visibility = View.GONE
                            }
                            .start()
                    }
                }
                
                // Reset các flag cho lần swipe tiếp theo
                isSwipeCompleted = false
                currentSwipedViewHolder = null
            }
            
            // Phương thức để enable/disable swipe từ bên ngoài
            fun setSwipeEnabled(enabled: Boolean) {
                swipeEnabled = enabled
            }
        }
        
        val itemTouchHelper = ItemTouchHelper(customSwipeCallback!!)
        itemTouchHelper.attachToRecyclerView(binding.recyclerViewCallLogs)
    }
    
    private fun setupClickListeners() {
        // Edit button
        binding.btnEdit.setOnClickListener {
            enterEditMode()
        }
        
        // Done button
        binding.btnDone.setOnClickListener {
            exitEditMode()
        }
        
        // Clear button
        binding.btnClear.setOnClickListener {
            showClearAllConfirmationDialog()
        }
        
        // Segmented control listeners
        binding.tabAll.setOnClickListener {
            setFilterType(RecentsViewModel.FilterType.ALL)
            updateSegmentedControlUI(RecentsViewModel.FilterType.ALL)
        }
        
        binding.tabMissed.setOnClickListener {
            setFilterType(RecentsViewModel.FilterType.MISSED)
            updateSegmentedControlUI(RecentsViewModel.FilterType.MISSED)
        }
    }
    
    private fun setupSearchBar() {
        // Setup search EditText with TextWatcher for real-time search
        binding.editTextSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                // Real-time search as user types - không trim để giữ khoảng trống
                val query = s?.toString() ?: ""
                viewModel.setSearchQuery(query)
                
                // Show/hide clear button based on text content (trim chỉ để check empty)
                binding.buttonClearSearch.visibility = if (query.trim().isNotEmpty()) View.VISIBLE else View.GONE
            }
            
            override fun afterTextChanged(s: Editable?) {}
        })
        
        // Handle search action from keyboard
        binding.editTextSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val query = binding.editTextSearch.text.toString()
                viewModel.setSearchQuery(query)
                // Hide keyboard
                hideKeyboard()
                true
            } else {
                false
            }
        }
        
        // Handle search bar container click to focus EditText
        binding.searchBar.setOnClickListener {
            binding.editTextSearch.requestFocus()
            showKeyboard()
        }
        
        // Clear search button
        binding.buttonClearSearch.setOnClickListener {
            binding.editTextSearch.setText("")
            viewModel.clearSearch()
            binding.buttonClearSearch.visibility = View.GONE
            hideKeyboard()
        }
        
        // Voice search button (placeholder for future implementation)
        binding.buttonVoiceSearch.setOnClickListener {
            // TODO: Implement voice search functionality
            android.widget.Toast.makeText(context, "Voice search not implemented yet", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun showKeyboard() {
        val imm = requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.showSoftInput(binding.editTextSearch, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
    }
    
    private fun hideKeyboard() {
        val imm = requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.hideSoftInputFromWindow(binding.editTextSearch.windowToken, 0)
    }
    
    private fun updateEmptyState(isEmpty: Boolean) {
        if (isEmpty) {
            binding.recyclerViewCallLogs.visibility = View.GONE
            binding.emptyStateLayout.visibility = View.VISIBLE
            
            // Update empty state message based on search query
            val searchQuery = viewModel.searchQuery.value ?: ""
            val emptyTitle = binding.emptyStateLayout.findViewById<TextView>(R.id.empty_title)
            val emptySubtitle = binding.emptyStateLayout.findViewById<TextView>(R.id.empty_subtitle)
            
            if (searchQuery.trim().isNotEmpty()) {
                // Search result is empty
                emptyTitle?.text = "No results"
                emptySubtitle?.text = "No calls found for \"$searchQuery\""
            } else {
                // No calls at all
                emptyTitle?.text = "No recents"
                emptySubtitle?.text = "No call recorded"
            }
        } else {
            binding.recyclerViewCallLogs.visibility = View.VISIBLE
            binding.emptyStateLayout.visibility = View.GONE
        }
    }
    
    private fun initializeSegmentedControl() {
        // Initialize with All tab selected
        updateSegmentedControlUI(RecentsViewModel.FilterType.ALL)
    }
    
    private fun observeViewModel() {
        viewModel.callLogs.observe(viewLifecycleOwner) { callLogs ->
            callLogAdapter.updateCallLogs(callLogs)
            updateEmptyState(callLogs.isEmpty())
        }
        
        viewModel.filterType.observe(viewLifecycleOwner) { filterType ->
            updateFilterButtons(filterType)
        }
        
        viewModel.searchQuery.observe(viewLifecycleOwner) { query ->
            // Update clear button visibility based on search query
            binding.buttonClearSearch.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE
            
            // Update EditText if it's different from current text (to avoid infinite loop)
            if (binding.editTextSearch.text.toString() != query) {
                binding.editTextSearch.setText(query)
                binding.editTextSearch.setSelection(query.length)
            }
        }
        
        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            // Hide empty state when loading
            if (isLoading) {
                binding.emptyStateLayout.visibility = View.GONE
            }
        }
    }
    
    private fun setFilterType(filterType: RecentsViewModel.FilterType) {
        viewModel.setFilterType(filterType)
    }
    
    private fun updateFilterButtons(filterType: RecentsViewModel.FilterType) {
        updateSegmentedControlUI(filterType)
    }
    
    private fun updateSegmentedControlUI(filterType: RecentsViewModel.FilterType) {
        when (filterType) {
            RecentsViewModel.FilterType.ALL -> {
                // Update All tab
                binding.tabAll.setBackgroundResource(R.drawable.segmented_control_tab_selected)
                val allTextView = binding.tabAll.getChildAt(0) as? TextView
                allTextView?.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.black))
                allTextView?.typeface = android.graphics.Typeface.DEFAULT_BOLD
                
                // Update Missed tab
                binding.tabMissed.setBackgroundResource(R.drawable.segmented_control_tab_unselected)
                val missedTextView = binding.tabMissed.getChildAt(0) as? TextView
                missedTextView?.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.darker_gray))
                missedTextView?.typeface = android.graphics.Typeface.DEFAULT
            }
            RecentsViewModel.FilterType.MISSED -> {
                // Update All tab
                binding.tabAll.setBackgroundResource(R.drawable.segmented_control_tab_unselected)
                val allTextView = binding.tabAll.getChildAt(0) as? TextView
                allTextView?.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.darker_gray))
                allTextView?.typeface = android.graphics.Typeface.DEFAULT
                
                // Update Missed tab
                binding.tabMissed.setBackgroundResource(R.drawable.segmented_control_tab_selected)
                val missedTextView = binding.tabMissed.getChildAt(0) as? TextView
                missedTextView?.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.black))
                missedTextView?.typeface = android.graphics.Typeface.DEFAULT_BOLD
            }
        }
    }
    
    
    private fun makeCall(phoneNumber: String) {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CALL_PHONE) 
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                requireActivity(),
                arrayOf(Manifest.permission.CALL_PHONE),
                PERMISSION_REQUEST_CODE
            )
            return
        }
        
        // Kiểm tra có thể thực hiện cuộc gọi không
        if (!callOutgoingManager.canMakeCall()) {
            val error = callOutgoingManager.getCallError()
            android.widget.Toast.makeText(context, error ?: "Không thể thực hiện cuộc gọi", android.widget.Toast.LENGTH_LONG).show()
            return
        }
        
        // Luôn hiển thị dialog chọn SIM
        val availableSIMs = simHelper.getAvailableSIMCards()
        val dialog = SIMSelectionDialog(availableSIMs) { selectedSIM ->
            performCall(phoneNumber, selectedSIM)
        }
        dialog.show(parentFragmentManager, "sim_selection_recents")
    }
    
    /**
     * Thực hiện cuộc gọi với SIM đã chọn
     */
    private fun performCall(phoneNumber: String, simAccount: SIMAccount) {
        try {
            android.util.Log.d("RecentsFragment", "Making call to: $phoneNumber with SIM: ${simAccount.displayName}")
            
            val success = callOutgoingManager.makeOutgoingCall(
                phoneNumber = phoneNumber,
                callerDisplayName = null,
                simAccount = simAccount
            )
            
            if (success) {
                android.util.Log.d("RecentsFragment", "Call initiated successfully")
                // Lưu SIM đã sử dụng cho số này
                simHelper.saveCustomSIM(phoneNumber, simAccount)
            } else {
                android.widget.Toast.makeText(context, "Không thể thực hiện cuộc gọi", android.widget.Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            android.util.Log.e("RecentsFragment", "Error making call", e)
            android.widget.Toast.makeText(context, "Lỗi khi thực hiện cuộc gọi: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun navigateToContactDetail(callLog: CallLogEntry) {
        val intent = Intent(requireContext(), ContactDetailActivity::class.java)
        // Use phone number as display name if displayName is null or empty
        val displayName = callLog.displayName?.takeIf { it.isNotEmpty() } ?: callLog.phoneNumber
        intent.putExtra(ContactDetailActivity.EXTRA_CONTACT_NAME, displayName)
        intent.putExtra(ContactDetailActivity.EXTRA_CONTACT_PHONE, callLog.phoneNumber)
        intent.putExtra(ContactDetailActivity.EXTRA_CONTACT_SIM_ID, callLog.simId)
        intent.putExtra(ContactDetailActivity.EXTRA_CONTACT_SIM_NAME, callLog.simName)
        startActivity(intent)
    }
    
    private fun checkPermissions() {
        val permissions = arrayOf(
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.CALL_PHONE
        )
        
        val permissionsToRequest = permissions.filter {
            ContextCompat.checkSelfPermission(requireContext(), it) != PackageManager.PERMISSION_GRANTED
        }
        
        if (permissionsToRequest.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                requireActivity(),
                permissionsToRequest.toTypedArray(),
                PERMISSION_REQUEST_CODE
            )
        }
    }

    private fun enterEditMode() {
        isEditMode = true
        callLogAdapter.setEditMode(true)
        
        // Disable swipe when in edit mode
        customSwipeCallback?.let { callback ->
            (callback as? Any)?.let {
                it.javaClass.getDeclaredMethod("setSwipeEnabled", Boolean::class.java)
                    .invoke(it, false)
            }
        }
        
        // Hide Edit button, show Done and Clear buttons
        binding.btnEdit.visibility = View.GONE
        binding.editModeButtons.visibility = View.VISIBLE
    }
    
    private fun exitEditMode() {
        isEditMode = false
        callLogAdapter.setEditMode(false)
        
        // Re-enable swipe when exiting edit mode
        customSwipeCallback?.let { callback ->
            (callback as? Any)?.let {
                it.javaClass.getDeclaredMethod("setSwipeEnabled", Boolean::class.java)
                    .invoke(it, true)
            }
        }
        
        // Show Edit button, hide Done and Clear buttons
        binding.btnEdit.visibility = View.VISIBLE
        binding.editModeButtons.visibility = View.GONE
    }
    
    private fun showDeleteConfirmationDialog(callLog: CallLogEntry) {
        val displayName = callLog.displayName?.takeIf { it.isNotEmpty() } ?: callLog.phoneNumber
        val message = "Do you want to delete all call history"
        
        val dialog = DeleteConfirmationDialog(
            context = requireContext(),
            message = message,
            onDeleteClick = {
                performSingleDelete(callLog)
            }
        )
        dialog.show()
    }
    
    private fun showDeleteConfirmationDialogFromSwipe(callLog: CallLogEntry, position: Int, viewHolder: RecyclerView.ViewHolder) {
        val displayName = callLog.displayName?.takeIf { it.isNotEmpty() } ?: callLog.phoneNumber
        val message = "Do you want to delete call history for $displayName?"
        
        val dialog = DeleteConfirmationDialog(
            context = requireContext(),
            message = message,
            onDeleteClick = {
                // User confirmed - delete the item
                performSingleDelete(callLog)
            },
            onCancelClick = {
                // User cancelled - animate item back to original position
                animateItemBackToPosition(position, viewHolder)
            }
        )
        dialog.show()
    }
    
    private fun animateItemBackToPosition(position: Int, viewHolder: RecyclerView.ViewHolder) {
        // Notify adapter that item changed to reset its state
        callLogAdapter.notifyItemChanged(position)
        
        // Get the item view and animate it back to original position
        val itemView = viewHolder.itemView
        val foregroundView = itemView.findViewById<View>(R.id.foreground_layout)
        val backgroundView = itemView.findViewById<View>(R.id.background_layout)
        
        // Use smooth animation with all effects
        foregroundView?.let { fg ->
            fg.animate()
                .translationX(0f)
                .alpha(1.0f)
                .scaleY(1.0f)
                .setDuration(1200) // Slower animation for better visibility
                .setInterpolator(android.view.animation.DecelerateInterpolator(2.5f))
                .withStartAction {
                    // Reset elevation immediately
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                        fg.elevation = 0f
                    }
                }
                .withEndAction {
                    // Ensure all effects are reset
                    backgroundView?.visibility = View.GONE
                    backgroundView?.alpha = 0f
                    
                    // Reset delete icon scale
                    val deleteIcon = backgroundView?.findViewById<View>(R.id.btn_delete_swipe)
                    deleteIcon?.let { icon ->
                        icon.scaleX = 1f
                        icon.scaleY = 1f
                    }
                }
                .start()
        }
        
        // Animate background fade out smoothly
        backgroundView?.let { bg ->
            bg.animate()
                .alpha(0f)
                .setDuration(4200)
                .setInterpolator(android.view.animation.AccelerateInterpolator(1.5f))
                .withEndAction {
                    bg.visibility = View.GONE
                }
                .start()
        }
    }
    
    private fun showClearAllConfirmationDialog() {
        val message = "Do you want to delete all call history"
        
        val dialog = DeleteConfirmationDialog(
            context = requireContext(),
            message = message,
            onDeleteClick = {
                performClearAll()
            }
        )
        dialog.show()
    }
    
    private fun performSingleDelete(callLog: CallLogEntry) {
        // Delete single call log
        viewModel.deleteCallLog(callLog.id)
        
        // Remove SIM configuration for this phone number
        simHelper.removeCustomSIM(callLog.phoneNumber)
        
        android.widget.Toast.makeText(context, "Call deleted", android.widget.Toast.LENGTH_SHORT).show()
    }
    
    private fun performClearAll() {
        // Get all call logs
        val allCallLogs = callLogAdapter.getCallLogs()
        val allIds = allCallLogs.map { it.id }.toSet()
        val phoneNumbers = allCallLogs.map { it.phoneNumber }.distinct()
        
        // Delete all call logs
        viewModel.deleteMultipleCallLogs(allIds)
        
        // Remove SIM configurations for all phone numbers
        phoneNumbers.forEach { phoneNumber ->
            simHelper.removeCustomSIM(phoneNumber)
        }
        
        // Exit edit mode
        exitEditMode()
        
        android.widget.Toast.makeText(context, "All calls deleted", android.widget.Toast.LENGTH_SHORT).show()
    }
    
    

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

