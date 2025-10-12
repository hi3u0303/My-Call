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
import com.example.mycall.ui.base.BaseFragment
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
import com.example.mycall.ui.dialogs.DeletingDialog
import com.example.mycall.utils.SoundManager
import com.example.mycall.utils.VibrationManager

class RecentsFragment : BaseFragment() {

    private var _binding: FragmentRecentsBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var viewModel: RecentsViewModel
    private lateinit var callLogAdapter: CallLogAdapter
    private lateinit var simHelper: SIMHelper
    private lateinit var callOutgoingManager: CallOutgoingManager
    private lateinit var soundManager: SoundManager
    private lateinit var vibrationManager: VibrationManager
    private var customSwipeCallback: ItemTouchHelper.SimpleCallback? = null
    private var deletingDialog: DeletingDialog? = null
    
    private val PERMISSION_REQUEST_CODE = 1001
    private var isEditMode = false
    private var needsForceRefresh = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Scope ViewModel theo Activity để giữ cache xuyên suốt app lifecycle
        viewModel = ViewModelProvider(requireActivity())[RecentsViewModel::class.java]
        simHelper = SIMHelper(requireContext())
        callOutgoingManager = CallOutgoingManager(requireContext())
        soundManager = SoundManager.getInstance(requireContext())
        vibrationManager = VibrationManager.getInstance(requireContext())
        _binding = FragmentRecentsBinding.inflate(inflater, container, false)
        val root: View = binding.root

        setupRecyclerView()
        setupClickListeners()
        setupSearchBar()
        observeViewModel()
        initializeSegmentedControl()
        
        // Kiểm tra quyền
        checkPermissions()

        return root
    }
    
    private fun setupRecyclerView() {
        callLogAdapter = CallLogAdapter(
            callLogs = emptyList(),
            onItemClick = { callLog ->
                // Xử lý click mục nhật ký cuộc gọi - thực hiện cuộc gọi
                makeCall(callLog.phoneNumber)
            },
            onInfoClick = { callLog ->
                // Xử lý click nút thông tin - điều hướng đến chi tiết liên hệ
                navigateToContactDetail(callLog)
            },
            onDeleteClick = { callLog ->
                // Xử lý click xóa - hiển thị dialog xác nhận
                showDeleteConfirmationDialog(callLog)
            }
        )
        
        binding.recyclerViewCallLogs.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = callLogAdapter
        }
        
        // Thiết lập vuốt để xóa
        setupSwipeToDelete()
    }
    
    private fun setupSwipeToDelete() {
        // Tạo ItemTouchHelper.SimpleCallback tùy chỉnh với animation chậm hơn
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
            
            // Ghi đè để làm chậm tốc độ cần thiết để kích hoạt swipe
            override fun getSwipeEscapeVelocity(defaultValue: Float): Float {
                return defaultValue * 0.5f // Giảm tốc độ xuống 50% để animation chậm rãi hơn
            }
            
            // Ghi đè để tăng ngưỡng swipe, người dùng phải kéo xa hơn
            override fun getSwipeThreshold(viewHolder: RecyclerView.ViewHolder): Float {
                return 0.4f // Yêu cầu kéo 40% chiều rộng item để kích hoạt delete (chậm hơn)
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
                            // Tính toán giới hạn trượt - tăng lên để người dùng có thể kéo xa hơn
                            val swipeLimit = itemView.width * 0.20f // 20% chiều rộng item
                            val clampedDx = kotlin.math.max(dX, -swipeLimit)
                            
                            // Tính toán progress tuyến tính để animation mượt mà và có thể dự đoán
                            val progress = abs(clampedDx) / swipeLimit
                            // Sử dụng easing nhẹ hơn để animation không quá nhanh
                            val easedProgress = easeOutQuad(progress) // Đổi từ cubic sang quad để nhẹ hơn
                            val finalDx = -easedProgress * swipeLimit
                            
                            // Di chuyển foreground view với animation chậm rãi
                            foregroundView.translationX = finalDx
                            
                            // Hiển thị background với hiệu ứng chậm rãi và tách biệt
                            backgroundView?.let { bg ->
                                // Chỉ hiển thị background khi progress đạt ngưỡng nhất định để tránh hiệu ứng đè lên nhau
                                if (progress > 0.15f) { // Chỉ hiển thị khi kéo được 15% 
                                    bg.visibility = View.VISIBLE
                                    
                                    // Tính toán progress riêng cho background (bắt đầu từ 0.15f)
                                    val backgroundProgress = ((progress - 0.15f) / 0.85f).coerceIn(0f, 1f)
                                    
                                    // Tính toán vị trí background với animation chậm rãi hơn (responsive square)
                                    val backgroundWidth = itemView.height.toFloat() // Chiều rộng bằng chiều cao (hình vuông)
                                    val initialTranslationX = backgroundWidth * (1f - backgroundProgress * 0.8f) // Chậm hơn và không hoàn toàn vào
                                    
                                    // Di chuyển background từ phải sang trái chậm rãi
                                    bg.translationX = initialTranslationX
                                    
                                    // Fade in background chậm và mượt mà
                                    bg.alpha = (backgroundProgress * 0.9f).coerceIn(0f, 0.9f) // Không hoàn toàn opaque
                                    
                                    // Hiệu ứng scale cho delete icon chậm rãi hơn
                                    val deleteIcon = bg.findViewById<View>(R.id.btn_delete_swipe)
                                    deleteIcon?.let { icon ->
                                        val iconProgress = (backgroundProgress * 1.2f).coerceIn(0f, 1f)
                                        val scale = 0.6f + (iconProgress * 0.4f) // Scale từ 0.6 đến 1.0 (nhẹ hơn)
                                        icon.scaleX = scale
                                        icon.scaleY = scale
                                        icon.alpha = iconProgress // Fade in icon riêng biệt
                                    }
                                } else {
                                    // Ẩn background khi chưa đạt ngưỡng
                                    bg.visibility = View.GONE
                                    bg.alpha = 0f
                                }
                            }
                            
                            // Thêm hiệu ứng visual feedback nhẹ cho foreground để tránh đè lên nhau
                            val alpha = 1.0f - (progress * 0.15f) // Fade nhẹ hơn
                            foregroundView.alpha = alpha.coerceIn(0.85f, 1.0f)
                            
                            // Hiệu ứng elevation nhẹ và chậm rãi
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                                val elevationProgress = (progress * 0.8f).coerceIn(0f, 1f) // Chậm hơn
                                foregroundView.elevation = elevationProgress * 6f // Giảm từ 12dp xuống 6dp
                            }
                        } else {
                            // Reset về vị trí ban đầu nếu trượt phải
                            foregroundView.translationX = 0f
                            foregroundView.alpha = 1.0f
                            foregroundView.scaleY = 1.0f
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                                foregroundView.elevation = 0f
                            }
                            backgroundView?.let { bg ->
                                bg.visibility = View.GONE
                                bg.translationX = 0f // Reset vị trí background
                                bg.alpha = 0f
                            }
                        }
                    }
                } else {
                    super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
                }
            }
            
            // Hàm easing nhẹ hơn để animation mượt mà và chậm rãi
            private fun easeOutQuad(t: Float): Float {
                return 1f - (1f - t) * (1f - t)
            }
            
            // Hàm easing cũ (giữ lại để tương thích)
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
                        // Animate trở lại vị trí ban đầu một cách mượt mà và chậm rãi
                        fg.animate()
                            .translationX(0f)
                            .alpha(1.0f)
                            .setDuration(800) // Tăng thời gian animation để chậm rãi hơn
                            .setInterpolator(android.view.animation.DecelerateInterpolator(2.0f)) // Giảm độ mạnh của decelerate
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
                                backgroundView?.translationX = 0f // Reset vị trí background
                                
                                // Reset delete icon scale
                                val deleteIcon = backgroundView?.findViewById<View>(R.id.btn_delete_swipe)
                                deleteIcon?.let { icon ->
                                    icon.scaleX = 1f
                                    icon.scaleY = 1f
                                }
                            }
                            .start()
                    }
                    
                    // Animate background fade out chậm rãi
                    backgroundView?.let { bg ->
                        val slideOutDistance = viewHolder.itemView.height.toFloat() // Slide out by square width
                        bg.animate()
                            .alpha(0f)
                            .translationX(slideOutDistance) // Slide back out to right
                            .setDuration(600) // Chậm rãi hơn để mượt mà
                            .setInterpolator(android.view.animation.AccelerateInterpolator(1.5f))
                            .withEndAction {
                                bg.visibility = View.GONE
                                bg.translationX = 0f // Reset position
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
            // Rung khi nhấn nút edit
            vibrationManager.vibrateButtonClick()
            enterEditMode()
        }
        
        // Done button
        binding.btnDone.setOnClickListener {
            // Rung khi nhấn nút done
            vibrationManager.vibrateButtonClick()
            exitEditMode()
        }
        
        // Clear button
        binding.btnClear.setOnClickListener {
            // Rung khi nhấn nút clear
            vibrationManager.vibrateImportantButton()
            showClearAllConfirmationDialog()
        }
        
        // Segmented control listeners
        binding.tabAll.setOnClickListener {
            // Rung khi nhấn tab all
            vibrationManager.vibrateButtonClick()
            setFilterType(RecentsViewModel.FilterType.ALL)
            updateSegmentedControlUI(RecentsViewModel.FilterType.ALL)
        }
        
        binding.tabMissed.setOnClickListener {
            // Rung khi nhấn tab missed
            vibrationManager.vibrateButtonClick()
            setFilterType(RecentsViewModel.FilterType.MISSED)
            updateSegmentedControlUI(RecentsViewModel.FilterType.MISSED)
        }
    }
    
    private fun setupSearchBar() {
        // Setup search EditText with TextWatcher for real-time search
        binding.editTextSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                // Phát âm thanh click khi người dùng gõ
                if (count > 0) {
                    soundManager.playKeyClickSound()
                }
                
                // Real-time search as user types - không trim để giữ khoảng trống
                val query = s?.toString() ?: ""
                viewModel.setSearchQuery(query)
                
                // Update voice search button icon based on text
                updateVoiceSearchButton()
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
        binding.layoutSearch.setOnClickListener {
            // Rung khi nhấn search bar
            vibrationManager.vibrateButtonClick()
            binding.editTextSearch.requestFocus()
            showKeyboard()
        }
        
        // Voice search button - double as clear button when text exists
        binding.buttonVoiceSearch.setOnClickListener {
            // Rung khi nhấn nút voice search
            vibrationManager.vibrateButtonClick()
            val currentText = binding.editTextSearch.text.toString()
            if (currentText.isNotEmpty()) {
                // Clear search khi có text
                binding.editTextSearch.setText("")
                viewModel.clearSearch()
                hideKeyboard()
            } else {
                // Voice search khi không có text
                android.widget.Toast.makeText(context, "Voice search not implemented yet", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun updateVoiceSearchButton() {
        val hasText = binding.editTextSearch.text.toString().isNotEmpty()
        if (hasText) {
            // Hiển thị biểu tượng xóa khi có văn bản
            binding.buttonVoiceSearch.setImageResource(R.drawable.ic_delete)
        } else {
            // Hiển thị biểu tượng mic khi không có văn bản
            binding.buttonVoiceSearch.setImageResource(R.drawable.ic_mic)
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
        // Khởi tạo với tab Tất cả được chọn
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
            // Cập nhật EditText nếu nó khác với văn bản hiện tại (để tránh vòng lặp vô hạn)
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
                allTextView?.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
                allTextView?.typeface = android.graphics.Typeface.DEFAULT_BOLD
                
                // Update Missed tab
                binding.tabMissed.setBackgroundResource(R.drawable.segmented_control_tab_unselected)
                val missedTextView = binding.tabMissed.getChildAt(0) as? TextView
                missedTextView?.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
                missedTextView?.typeface = android.graphics.Typeface.DEFAULT
            }
            RecentsViewModel.FilterType.MISSED -> {
                // Update All tab
                binding.tabAll.setBackgroundResource(R.drawable.segmented_control_tab_unselected)
                val allTextView = binding.tabAll.getChildAt(0) as? TextView
                allTextView?.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
                allTextView?.typeface = android.graphics.Typeface.DEFAULT
                
                // Update Missed tab
                binding.tabMissed.setBackgroundResource(R.drawable.segmented_control_tab_selected)
                val missedTextView = binding.tabMissed.getChildAt(0) as? TextView
                missedTextView?.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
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
        if (!callOutgoingManager.canMakeCall(phoneNumber)) {
            val error = callOutgoingManager.getCallError(phoneNumber)
            android.widget.Toast.makeText(context, error ?: "Unable to make call", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        
        // Kiểm tra số lượng SIM
        val availableSIMs = simHelper.getAvailableSIMCards()
        if (availableSIMs.size == 1) {
            // Chỉ có 1 SIM - tự động sử dụng luôn
            performCall(phoneNumber, availableSIMs[0])
        } else {
            // Nhiều SIM - hiển thị dialog chọn
            val dialog = SIMSelectionDialog(availableSIMs) { selectedSIM ->
                performCall(phoneNumber, selectedSIM)
            }
            dialog.show(parentFragmentManager, "sim_selection_recents")
        }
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
                
                // TỐI ƯU: Refresh SIM cache sau khi thay đổi cấu hình SIM
                refreshSIMCacheIfNeeded()
                
                // Đánh dấu cần refresh để cập nhật khi quay lại fragment
                needsForceRefresh = true
            } else {
                android.widget.Toast.makeText(context, "Unable to make call", android.widget.Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            android.util.Log.e("RecentsFragment", "Error making call", e)
            android.widget.Toast.makeText(context, "Error while making call: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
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
        
        // Use smooth and slow animation
        foregroundView?.let { fg ->
            fg.animate()
                .translationX(0f)
                .alpha(1.0f)
                .setDuration(1000) // Chậm rãi nhưng không quá chậm
                .setInterpolator(android.view.animation.DecelerateInterpolator(2.0f))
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
                    backgroundView?.translationX = 0f // Reset vị trí background
                    
                    // Reset delete icon scale
                    val deleteIcon = backgroundView?.findViewById<View>(R.id.btn_delete_swipe)
                    deleteIcon?.let { icon ->
                        icon.scaleX = 1f
                        icon.scaleY = 1f
                    }
                }
                .start()
        }
        
        // Animate background slide out smoothly
        backgroundView?.let { bg ->
            val slideOutDistance = viewHolder.itemView.height.toFloat() // Slide out by square width
            bg.animate()
                .alpha(0f)
                .translationX(slideOutDistance) // Slide back out to right
                .setDuration(800)
                .setInterpolator(android.view.animation.AccelerateInterpolator(1.5f))
                .withEndAction {
                    bg.visibility = View.GONE
                    bg.translationX = 0f // Reset position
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
        // Hiển thị dialog "đang xóa"
        showDeletingDialog("Deleting call...")
        
        // Thực hiện xóa trong background thread để tránh block UI
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            try {
                // Delete single call log
                viewModel.deleteCallLog(callLog.id)
                
                // Remove SIM configuration for this phone number
                simHelper.removeCustomSIM(callLog.phoneNumber)
                
                // CRITICAL: Reset all visible ViewHolders to prevent background bleeding
                resetAllVisibleViewHolders()
                
                // Đóng dialog và hiển thị thông báo thành công
                hideDeletingDialog()
                android.widget.Toast.makeText(context, "The call has been deleted.", android.widget.Toast.LENGTH_SHORT).show()
                
                // Đánh dấu cần force refresh lần tới
                needsForceRefresh = true
                
            } catch (e: Exception) {
                // Xử lý lỗi nếu có
                hideDeletingDialog()
                android.widget.Toast.makeText(context, "Error when deleting call", android.widget.Toast.LENGTH_SHORT).show()
            }
        }, 800) // Delay 800ms để người dùng thấy animation
    }
    
    private fun performClearAll() {
        // Hiển thị dialog "đang xóa"
        showDeletingDialog("Deleting all calls...")
        
        // Thực hiện xóa trong background thread
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            try {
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
                
                // CRITICAL: Reset all visible ViewHolders to prevent background bleeding
                resetAllVisibleViewHolders()
                
                // Exit edit mode
                exitEditMode()
                
                // Đóng dialog và hiển thị thông báo thành công
                hideDeletingDialog()
                android.widget.Toast.makeText(context, "All calls have been deleted", android.widget.Toast.LENGTH_SHORT).show()
                
                // Đánh dấu cần force refresh lần tới
                needsForceRefresh = true
                
            } catch (e: Exception) {
                // Xử lý lỗi nếu có
                hideDeletingDialog()
                android.widget.Toast.makeText(context, "Error when deleting call", android.widget.Toast.LENGTH_SHORT).show()
            }
        }, 1000) // Delay 1 giây cho xóa tất cả
    }
    
    /**
     * Reset all visible ViewHolders to prevent background layer bleeding between items
     */
    private fun resetAllVisibleViewHolders() {
        val layoutManager = binding.recyclerViewCallLogs.layoutManager as? androidx.recyclerview.widget.LinearLayoutManager
        layoutManager?.let { lm ->
            val firstVisible = lm.findFirstVisibleItemPosition()
            val lastVisible = lm.findLastVisibleItemPosition()
            
            // Reset all visible ViewHolders
            for (i in firstVisible..lastVisible) {
                val viewHolder = binding.recyclerViewCallLogs.findViewHolderForAdapterPosition(i)
                viewHolder?.let { vh ->
                    callLogAdapter.resetItemToInitialState(vh)
                }
            }
        }
    }
    
    /**
     * Refresh SIM cache khi cần thiết để đảm bảo dữ liệu SIM luôn cập nhật
     */
    private fun refreshSIMCacheIfNeeded() {
        try {
            // Refresh SIM cache trong RecentsHelper để đảm bảo dữ liệu SIM luôn cập nhật
            viewModel.refreshSIMCache()
        } catch (e: Exception) {
            android.util.Log.e("RecentsFragment", "Error refreshing SIM cache", e)
        }
    }
    
    

    override fun getMainContentView(): View? {
        return _binding?.recyclerViewCallLogs
    }
    
    override fun onResume() {
        super.onResume()
        // Chỉ force refresh khi cần thiết (sau gọi điện, xóa call log)
        // Ngược lại sử dụng cache để tránh delay
        if (needsForceRefresh) {
            refreshCallLogs()
            needsForceRefresh = false
        } else {
            // Load với cache - nhanh hơn nhiều
            if (::viewModel.isInitialized) {
                viewModel.loadCallLogs(forceRefresh = false)
            }
        }
    }
    
    override fun onStart() {
        super.onStart()
        // onResume() sẽ xử lý load data, không cần load ở đây
        // Tránh load 2 lần liên tiếp gây delay
    }
    
    /**
     * Hiển thị dialog "đang xóa"
     */
    private fun showDeletingDialog(message: String) {
        if (deletingDialog?.isVisible == true) {
            return // Đã có dialog đang hiển thị
        }
        
        deletingDialog = DeletingDialog.newInstance(message)
        deletingDialog?.show(parentFragmentManager, "deleting_dialog")
    }
    
    /**
     * Ẩn dialog "đang xóa"
     */
    private fun hideDeletingDialog() {
        deletingDialog?.dismiss()
        deletingDialog = null
    }
    
    /**
     * Refresh call logs data
     */
    private fun refreshCallLogs() {
        if (::viewModel.isInitialized) {
            viewModel.loadCallLogs(forceRefresh = true) // Force refresh khi cần thiết
        }
    }
    
    /**
     * Public method để refresh call logs từ bên ngoài
     * Được sử dụng khi có cuộc gọi mới từ các fragment khác
     */
    fun refreshCallLogsFromExternal() {
        refreshCallLogs()
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        // Cleanup dialog nếu đang hiển thị
        hideDeletingDialog()
        _binding = null
    }
}

