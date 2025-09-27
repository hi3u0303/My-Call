package com.example.mycall.ui.recents

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mycall.R
import com.example.mycall.call.CallLogEntry
import com.example.mycall.databinding.FragmentRecentsBinding
import com.example.mycall.ui.contact.ContactDetailActivity
import com.example.mycall.data.sim.SIMHelper
import com.example.mycall.data.sim.SIMAccount
import com.example.mycall.ui.contacts.SIMSelectionDialog
import com.example.mycall.call.CallOutgoingManager

class RecentsFragment : Fragment() {

    private var _binding: FragmentRecentsBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var viewModel: RecentsViewModel
    private lateinit var callLogAdapter: CallLogAdapter
    private lateinit var simHelper: SIMHelper
    private lateinit var callOutgoingManager: CallOutgoingManager
    
    private val PERMISSION_REQUEST_CODE = 1001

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
            }
        )
        
        binding.recyclerViewCallLogs.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = callLogAdapter
        }
    }
    
    private fun setupClickListeners() {
        // Edit button
        binding.btnEdit.setOnClickListener {
            // TODO: Implement edit functionality
        }
        
        // Segmented control listener
        binding.segmentedControl.setOnSelectionChangedListener { index ->
            when (index) {
                0 -> setFilterType(RecentsViewModel.FilterType.ALL)
                1 -> setFilterType(RecentsViewModel.FilterType.MISSED)
            }
        }
    }
    
    private fun setupSearchBar() {
        binding.searchBar.setOnClickListener {
            // TODO: Implement search functionality
        }
    }
    
    private fun observeViewModel() {
        viewModel.callLogs.observe(viewLifecycleOwner) { callLogs ->
            callLogAdapter.updateCallLogs(callLogs)
        }
        
        viewModel.filterType.observe(viewLifecycleOwner) { filterType ->
            updateFilterButtons(filterType)
        }
        
        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            // TODO: Show/hide loading indicator
        }
    }
    
    private fun setFilterType(filterType: RecentsViewModel.FilterType) {
        viewModel.setFilterType(filterType)
    }
    
    private fun updateFilterButtons(filterType: RecentsViewModel.FilterType) {
        when (filterType) {
            RecentsViewModel.FilterType.ALL -> {
                binding.segmentedControl.selectTab(0)
            }
            RecentsViewModel.FilterType.MISSED -> {
                binding.segmentedControl.selectTab(1)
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

