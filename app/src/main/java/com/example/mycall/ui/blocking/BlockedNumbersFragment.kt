package com.example.mycall.ui.blocking

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mycall.call.CallScreeningHelper
import com.example.mycall.databinding.FragmentBlockedNumbersBinding
import com.example.mycall.utils.SoundManager
import kotlinx.coroutines.launch

/**
 * Fragment hiển thị danh sách số bị chặn
 */
class BlockedNumbersFragment : Fragment() {
    
    private var _binding: FragmentBlockedNumbersBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var callScreeningHelper: CallScreeningHelper
    private lateinit var blockedNumbersAdapter: BlockedNumbersAdapter
    private lateinit var soundManager: SoundManager
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBlockedNumbersBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        callScreeningHelper = CallScreeningHelper(requireContext())
        soundManager = SoundManager.getInstance(requireContext())
        setupRecyclerView()
        setupClickListeners()
        loadBlockedNumbers()
    }
    
    private fun setupRecyclerView() {
        blockedNumbersAdapter = BlockedNumbersAdapter(
            onRemoveClick = { phoneNumber ->
                removeBlockedNumber(phoneNumber)
            },
            onViewDetailsClick = { phoneNumber ->
                viewNumberDetails(phoneNumber)
            }
        )
        
        binding.blockCallers.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = blockedNumbersAdapter
        }
    }
    
    private fun setupClickListeners() {
        binding.fabAddNumber.setOnClickListener {
            showAddNumberDialog()
        }
        
        binding.btnAll.setOnClickListener {
            showAllBlockedNumbers()
        }
        
        binding.searchInput.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                // Phát âm thanh click khi người dùng gõ
                if (count > 0) {
                    soundManager.playKeyClickSound()
                }
                filterBlockedNumbers(s?.toString() ?: "")
            }
            
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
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
                Toast.makeText(requireContext(), "Lỗi khi tải danh sách: ${e.message}", Toast.LENGTH_SHORT).show()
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
                    Toast.makeText(requireContext(), "Đã xóa số $phoneNumber khỏi danh sách chặn", Toast.LENGTH_SHORT).show()
                    loadBlockedNumbers()
                } else {
                    Toast.makeText(requireContext(), "Lỗi khi xóa số $phoneNumber", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Lỗi: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun viewNumberDetails(phoneNumber: String) {
        val numberInfo = callScreeningHelper.getNumberInfo(phoneNumber)
        val dialog = NumberDetailsDialog.newInstance(numberInfo)
        dialog.show(childFragmentManager, "NumberDetailsDialog")
    }
    
    private fun showAddNumberDialog() {
        val dialog = AddNumberDialog { phoneNumber ->
            addBlockedNumber(phoneNumber)
        }
        dialog.show(childFragmentManager, "AddNumberDialog")
    }
    
    private fun addBlockedNumber(phoneNumber: String) {
        lifecycleScope.launch {
            try {
                val success = callScreeningHelper.addBlockedNumberToAllMethods(phoneNumber)
                if (success) {
                    Toast.makeText(requireContext(), "Đã thêm số $phoneNumber vào danh sách chặn", Toast.LENGTH_SHORT).show()
                    loadBlockedNumbers()
                } else {
                    Toast.makeText(requireContext(), "Lỗi khi thêm số $phoneNumber", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Lỗi: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun showAllBlockedNumbers() {
        // Show all blocked numbers without any filter
        loadBlockedNumbers()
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
                Toast.makeText(requireContext(), "Lỗi khi tìm kiếm: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun updateEmptyState(isEmpty: Boolean) {
        binding.emptyState.visibility = if (isEmpty) View.VISIBLE else View.GONE
        binding.blockCallers.visibility = if (isEmpty) View.GONE else View.VISIBLE
    }
    
    override fun onResume() {
        super.onResume()
        // Refresh the blocked numbers list when returning to the fragment
        loadBlockedNumbers()
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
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
