package com.example.mycall.ui.blocking

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mycall.R
import com.example.mycall.call.CallScreeningHelper
import com.example.mycall.databinding.ActivityBlockedNumbersBinding
import com.example.mycall.utils.SoundManager
import com.example.mycall.utils.AnalyticsHelper
import kotlinx.coroutines.launch

/**
 * Activity quản lý danh sách số bị chặn
 * Chứa toàn bộ logic mà không sử dụng Fragment
 */
class BlockedNumbersActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityBlockedNumbersBinding
    private lateinit var callScreeningHelper: CallScreeningHelper
    private lateinit var blockedNumbersAdapter: BlockedNumbersAdapter
    private lateinit var soundManager: SoundManager
    
    private var isSelectionMode = false
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBlockedNumbersBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        initializeHelpers()
        setupRecyclerView()
        setupClickListeners()
        loadBlockedNumbers()
    }
    
    private fun initializeHelpers() {
        callScreeningHelper = CallScreeningHelper(this)
        soundManager = SoundManager.getInstance(this)
    }
    
    private fun setupRecyclerView() {
        blockedNumbersAdapter = BlockedNumbersAdapter(
            onRemoveClick = { phoneNumber ->
                removeBlockedNumber(phoneNumber)
            },
            onItemClick = { phoneNumber ->
                // Handle item click in selection mode
                updateRestoreButtonState()
            }
        )
        
        binding.blockCallers.apply {
            layoutManager = LinearLayoutManager(this@BlockedNumbersActivity)
            adapter = blockedNumbersAdapter
        }
    }
    
    private fun setupClickListeners() {
        // Back button
        binding.btnBack.setOnClickListener {
            soundManager.playKeyClickSound()
            onBackPressedDispatcher.onBackPressed()
        }
        
        // Restore button - Enter selection mode
        binding.btnRestore.setOnClickListener {
            soundManager.playKeyClickSound()
            enterSelectionMode()
        }
        
        // Cancel selection button
        binding.btnCancelSelection.setOnClickListener {
            soundManager.playKeyClickSound()
            exitSelectionMode()
        }
        
        // Restore selected button - Unblock selected numbers
        binding.btnRestoreSelected.setOnClickListener {
            soundManager.playKeyClickSound()
            restoreSelectedNumbers()
        }
        
        // FAB - Add number
        binding.fabAddNumber.setOnClickListener {
            soundManager.playKeyClickSound()
            showAddNumberDialog()
        }
        
        // Voice search button - double as clear button when text exists
        binding.buttonVoiceSearch.setOnClickListener {
            soundManager.playKeyClickSound()
            val currentText = binding.editTextSearch.text.toString()
            if (currentText.isNotEmpty()) {
                // Xóa text khi nhấn nút voice search (giống như clear search)
                binding.editTextSearch.text.clear()
            } else {
                Toast.makeText(this, "Voice search function will be added later", Toast.LENGTH_SHORT).show()
            }
        }
        
        // Search input
        binding.editTextSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                // Phát âm thanh click khi người dùng gõ
                if (count > 0) {
                    soundManager.playKeyClickSound()
                }
                
                filterBlockedNumbers(s?.toString() ?: "")
                
                // Update voice search button icon based on text
                updateVoiceSearchButton()
            }
            
            override fun afterTextChanged(s: Editable?) {}
        })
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
    
    private fun enterSelectionMode() {
        isSelectionMode = true
        
        // Hide restore button, show action buttons
        binding.btnRestore.visibility = View.GONE
        binding.actionButtons.visibility = View.VISIBLE
        
        // Enable selection mode in adapter
        blockedNumbersAdapter.setSelectionMode(true)
        
        // Hide FAB
        binding.fabAddNumber.visibility = View.GONE
        
        updateRestoreButtonState()
    }
    
    private fun exitSelectionMode() {
        isSelectionMode = false
        
        // Show restore button, hide action buttons
        binding.btnRestore.visibility = View.VISIBLE
        binding.actionButtons.visibility = View.GONE
        
        // Disable selection mode in adapter
        blockedNumbersAdapter.setSelectionMode(false)
        
        // Show FAB
        binding.fabAddNumber.visibility = View.VISIBLE
    }
    
    private fun updateRestoreButtonState() {
        val selectedCount = blockedNumbersAdapter.getSelectedItems().size
        binding.btnRestoreSelected.isEnabled = selectedCount > 0
        binding.btnRestoreSelected.alpha = if (selectedCount > 0) 1.0f else 0.5f
    }
    
    private fun restoreSelectedNumbers() {
        val selectedNumbers = blockedNumbersAdapter.getSelectedItems()
        
        if (selectedNumbers.isEmpty()) {
            Toast.makeText(this, "Vui lòng chọn ít nhất một số để khôi phục", Toast.LENGTH_SHORT).show()
            return
        }
        
        lifecycleScope.launch {
            var successCount = 0
            var failCount = 0
            
            selectedNumbers.forEach { phoneNumber ->
                try {
                    val success = callScreeningHelper.removeBlockedNumberFromAllMethods(phoneNumber)
                    if (success) {
                        successCount++
                    } else {
                        failCount++
                    }
                } catch (e: Exception) {
                    failCount++
                }
            }
            
            // Show result
            val message = buildString {
                if (successCount > 0) {
                    append("Đã khôi phục $successCount số")
                }
                if (failCount > 0) {
                    if (successCount > 0) append(", ")
                    append("$failCount số thất bại")
                }
            }
            
            Toast.makeText(this@BlockedNumbersActivity, message, Toast.LENGTH_SHORT).show()
            
            // Exit selection mode and reload list
            exitSelectionMode()
            loadBlockedNumbers()
        }
    }
    
    private fun loadBlockedNumbers() {
        lifecycleScope.launch {
            try {
                val blockedNumbers = callScreeningHelper.getBlockedNumbers().toList()
                val systemBlockedNumbers = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                    callScreeningHelper.getSystemBlockedNumbers()
                } else {
                    emptyList()
                }
                val carrierBlockedNumbers = callScreeningHelper.getCarrierBlockedNumbers().toList()
                
                val allBlockedNumbers = (blockedNumbers + systemBlockedNumbers + carrierBlockedNumbers)
                    .distinct()
                    .map { number ->
                        BlockedNumberItem(
                            phoneNumber = number,
                            blockingMethod = getBlockingMethodForNumber(number),
                            isSystemBlocked = systemBlockedNumbers.contains(number),
                            isCarrierBlocked = carrierBlockedNumbers.contains(number)
                        )
                    }
                
                blockedNumbersAdapter.submitList(allBlockedNumbers)
                updateEmptyState(allBlockedNumbers.isEmpty())
                
            } catch (e: Exception) {
                Toast.makeText(this@BlockedNumbersActivity, "Lỗi khi tải danh sách: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun getBlockingMethodForNumber(phoneNumber: String): String {
        val normalizedNumber = phoneNumber.replace(Regex("[^0-9+]"), "")
        
        val isAppBlocked = callScreeningHelper.getBlockedNumbers().contains(normalizedNumber)
        val isSystemBlocked = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            callScreeningHelper.getSystemBlockedNumbers().contains(normalizedNumber)
        } else false
        val isCarrierBlocked = callScreeningHelper.getCarrierBlockedNumbers().contains(normalizedNumber)
        
        return when {
            isAppBlocked && isSystemBlocked && isCarrierBlocked -> "Tất cả"
            isAppBlocked && isSystemBlocked -> "Ứng dụng + Hệ thống"
            isAppBlocked && isCarrierBlocked -> "Ứng dụng + Nhà mạng"
            isSystemBlocked && isCarrierBlocked -> "Hệ thống + Nhà mạng"
            isAppBlocked -> "Ứng dụng"
            isSystemBlocked -> "Hệ thống"
            isCarrierBlocked -> "Nhà mạng"
            else -> "Không xác định"
        }
    }
    
    private fun removeBlockedNumber(phoneNumber: String) {
        lifecycleScope.launch {
            try {
                val success = callScreeningHelper.removeBlockedNumberFromAllMethods(phoneNumber)
                if (success) {
                    // Log analytics event
                    AnalyticsHelper.logNumberUnblocked()
                    
                    Toast.makeText(this@BlockedNumbersActivity, "Đã xóa số $phoneNumber khỏi danh sách chặn", Toast.LENGTH_SHORT).show()
                    loadBlockedNumbers()
                } else {
                    Toast.makeText(this@BlockedNumbersActivity, "Lỗi khi xóa số $phoneNumber", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                // Log exception to Crashlytics
                AnalyticsHelper.logException(e)
                AnalyticsHelper.logCrashMessage("Failed to remove blocked number")
                
                Toast.makeText(this@BlockedNumbersActivity, "Lỗi: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun showAddNumberDialog() {
        val dialog = AddNumberDialog(
            activity = this,
            onNumberAdded = { phoneNumber ->
                addBlockedNumber(phoneNumber)
            }
        )
        dialog.show()
    }
    
    private fun addBlockedNumber(phoneNumber: String) {
        lifecycleScope.launch {
            try {
                val success = callScreeningHelper.addBlockedNumberToAllMethods(phoneNumber)
                if (success) {
                    // Log analytics event
                    AnalyticsHelper.logNumberBlocked("manual")
                    
                    Toast.makeText(this@BlockedNumbersActivity, "Đã thêm số $phoneNumber vào danh sách chặn", Toast.LENGTH_SHORT).show()
                    loadBlockedNumbers()
                } else {
                    Toast.makeText(this@BlockedNumbersActivity, "Lỗi khi thêm số $phoneNumber", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                // Log exception to Crashlytics
                AnalyticsHelper.logException(e)
                AnalyticsHelper.logCrashMessage("Failed to add blocked number")
                
                Toast.makeText(this@BlockedNumbersActivity, "Lỗi: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun filterBlockedNumbers(query: String) {
        lifecycleScope.launch {
            try {
                val allBlockedNumbers = callScreeningHelper.getBlockedNumbers().toList()
                val systemBlockedNumbers = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                    callScreeningHelper.getSystemBlockedNumbers()
                } else {
                    emptyList()
                }
                val carrierBlockedNumbers = callScreeningHelper.getCarrierBlockedNumbers().toList()
                
                val allNumbers = (allBlockedNumbers + systemBlockedNumbers + carrierBlockedNumbers)
                    .distinct()
                    .map { number ->
                        BlockedNumberItem(
                            phoneNumber = number,
                            blockingMethod = getBlockingMethodForNumber(number),
                            isSystemBlocked = systemBlockedNumbers.contains(number),
                            isCarrierBlocked = carrierBlockedNumbers.contains(number)
                        )
                    }
                
                val filteredNumbers = if (query.isBlank()) {
                    allNumbers
                } else {
                    allNumbers.filter { 
                        it.phoneNumber.contains(query, ignoreCase = true) ||
                        it.blockingMethod.contains(query, ignoreCase = true)
                    }
                }
                
                blockedNumbersAdapter.submitList(filteredNumbers)
                updateEmptyState(filteredNumbers.isEmpty())
                
            } catch (e: Exception) {
                Toast.makeText(this@BlockedNumbersActivity, "Lỗi khi tìm kiếm: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun updateEmptyState(isEmpty: Boolean) {
        binding.emptyState.visibility = if (isEmpty) View.VISIBLE else View.GONE
        binding.blockCallers.visibility = if (isEmpty) View.GONE else View.VISIBLE
    }
    
    override fun onResume() {
        super.onResume()
        // Refresh the blocked numbers list when returning to the activity
        loadBlockedNumbers()
    }
    
    override fun onBackPressed() {
        if (isSelectionMode) {
            // Exit selection mode instead of closing activity
            exitSelectionMode()
        } else {
            super.onBackPressed()
        }
    }
    
    /**
     * Data class cho item số bị chặn
     */
    data class BlockedNumberItem(
        val phoneNumber: String,
        val blockingMethod: String,
        val isSystemBlocked: Boolean,
        val isCarrierBlocked: Boolean
    )
}
