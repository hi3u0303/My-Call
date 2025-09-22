package com.example.mycall.ui.contacts

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.R
import com.example.mycall.data.contact.Contact
import com.example.mycall.data.contact.ContactHelper
import com.example.mycall.data.sim.SIMAccount
import com.example.mycall.data.sim.SIMHelper
import com.example.mycall.ui.adapter.ContactAdapter

class ContactsFragment : Fragment() {

    private lateinit var contactsViewModel: ContactsViewModel
    private lateinit var simHelper: SIMHelper
    private lateinit var contactHelper: ContactHelper
    private lateinit var contactAdapter: ContactAdapter
    private var contactList = mutableListOf<Contact>()
    private var selectedSIM: SIMAccount? = null
    
    // UI Components
    private lateinit var textSimName: TextView
    private lateinit var textContactCount: TextView
    private lateinit var recyclerContactList: RecyclerView
    private lateinit var buttonSelectSIM: Button
    private lateinit var editTextSearch: EditText
    private lateinit var buttonSearch: Button
    private lateinit var imageSimIcon: ImageView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        contactsViewModel = ViewModelProvider(this).get(ContactsViewModel::class.java)
        simHelper = SIMHelper(requireContext())
        contactHelper = ContactHelper(requireContext())
        
        val root = inflater.inflate(R.layout.fragment_contacts, container, false)
        
        initViews(root)
        setupRecyclerView()
        setupClickListeners()
        
        return root
    }
    
    private fun initViews(root: View) {
        textSimName = root.findViewById(R.id.text_sim_name)
        textContactCount = root.findViewById(R.id.text_contact_count)
        recyclerContactList = root.findViewById(R.id.recycler_contact_list)
        buttonSelectSIM = root.findViewById(R.id.button_select_sim)
        editTextSearch = root.findViewById(R.id.edit_text_search)
        buttonSearch = root.findViewById(R.id.button_search)
        imageSimIcon = root.findViewById(R.id.image_sim_icon)
    }
    
    private fun setupRecyclerView() {
        contactAdapter = ContactAdapter(contactList,
            onCallClick = { contact ->
                makeCall(contact.phoneNumber, contact.simId)
            },
            onFavoriteClick = { contact ->
                toggleFavorite(contact)
            }
        )
        
        recyclerContactList.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = contactAdapter
        }
    }
    
    private fun setupClickListeners() {
        buttonSelectSIM.setOnClickListener {
            showSIMSelectionDialog()
        }
        
        buttonSearch.setOnClickListener {
            searchContacts()
        }
    }
    
    private fun showSIMSelectionDialog() {
        if (checkPermissions()) {
            val availableSIMs = simHelper.getAvailableSIMCards()
            val dialog = SIMSelectionDialog(availableSIMs) { sim ->
                selectedSIM = sim
                updateSIMInfo(sim)
                loadContactsFromSIM(sim)
            }
            dialog.show(parentFragmentManager, "sim_selection")
        } else {
            requestPermissions()
        }
    }
    
    private fun updateSIMInfo(sim: SIMAccount) {
        textSimName.text = sim.displayName
        imageSimIcon.setImageResource(R.drawable.ic_sim_card)
    }
    
    private fun loadContactsFromSIM(sim: SIMAccount) {
        if (checkContactPermissions()) {
            try {
                val contacts = contactHelper.getContactsFromSIM(sim.subscriptionId)
                contactList.clear()
                contactList.addAll(contacts)
                contactAdapter.notifyDataSetChanged()
                
                updateContactStatus(contacts)
                
                Toast.makeText(context, "Đã tải ${contacts.size} liên lạc từ ${sim.displayName}", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Log.e("ContactsFragment", "Error loading contacts", e)
                Toast.makeText(context, "Lỗi khi tải danh sách liên lạc", Toast.LENGTH_SHORT).show()
            }
        } else {
            requestContactPermissions()
        }
    }
    
    private fun updateContactStatus(contacts: List<Contact>) {
        textContactCount.text = "Số liên lạc: ${contacts.size}"
    }
    
    private fun searchContacts() {
        val query = editTextSearch.text.toString().trim()
        if (query.isEmpty()) {
            // Hiển thị lại tất cả liên lạc của SIM đã chọn
            selectedSIM?.let { sim ->
                loadContactsFromSIM(sim)
            }
        } else {
            val searchResults = contactHelper.searchContacts(query)
            contactList.clear()
            contactList.addAll(searchResults)
            contactAdapter.notifyDataSetChanged()
            
            updateContactStatus(searchResults)
        }
    }
    
    private fun makeCall(phoneNumber: String, simId: Int) {
        if (checkCallPermission()) {
            val intent = Intent(Intent.ACTION_CALL)
            intent.data = Uri.parse("tel:$phoneNumber")
            
            // Thêm thông tin SIM vào intent
            if (simId != -1) {
                intent.putExtra("android.telecom.extra.PHONE_ACCOUNT_HANDLE", simId)
            }
            
            startActivity(intent)
            
            // Lưu SIM đã sử dụng cho số này
            selectedSIM?.let { sim ->
                simHelper.saveCustomSIM(phoneNumber, sim)
            }
        } else {
            requestCallPermission()
        }
    }
    
    private fun toggleFavorite(contact: Contact) {
        // TODO: Implement favorite toggle logic
        Toast.makeText(context, "Đã ${if (contact.isFavorite) "bỏ" else "thêm"} yêu thích ${contact.displayName}", Toast.LENGTH_SHORT).show()
    }
    
    private fun checkPermissions(): Boolean {
        return ActivityCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    private fun checkContactPermissions(): Boolean {
        return ActivityCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    private fun checkCallPermission(): Boolean {
        return ActivityCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    private fun requestPermissions() {
        ActivityCompat.requestPermissions(
            requireActivity(),
            arrayOf(Manifest.permission.READ_PHONE_STATE),
            REQUEST_PERMISSIONS
        )
    }
    
    private fun requestContactPermissions() {
        ActivityCompat.requestPermissions(
            requireActivity(),
            arrayOf(Manifest.permission.READ_CONTACTS),
            REQUEST_CONTACT_PERMISSIONS
        )
    }
    
    private fun requestCallPermission() {
        ActivityCompat.requestPermissions(
            requireActivity(),
            arrayOf(Manifest.permission.CALL_PHONE),
            REQUEST_CALL_PERMISSION
        )
    }
    
    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            REQUEST_PERMISSIONS -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    showSIMSelectionDialog()
                } else {
                    Toast.makeText(context, "Cần quyền truy cập thông tin SIM", Toast.LENGTH_LONG).show()
                }
            }
            REQUEST_CONTACT_PERMISSIONS -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    selectedSIM?.let { sim ->
                        loadContactsFromSIM(sim)
                    }
                } else {
                    Toast.makeText(context, "Cần quyền truy cập danh bạ", Toast.LENGTH_LONG).show()
                }
            }
            REQUEST_CALL_PERMISSION -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    // Permission granted, user can make call now
                } else {
                    Toast.makeText(context, "Cần quyền gọi điện", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    
    companion object {
        private const val REQUEST_PERMISSIONS = 1001
        private const val REQUEST_CONTACT_PERMISSIONS = 1002
        private const val REQUEST_CALL_PERMISSION = 1003
    }
}

