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
import android.text.TextWatcher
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
    private var allContacts = mutableListOf<Contact>() // Lưu tất cả contacts để search
    
    // UI Components
    private lateinit var recyclerContactList: RecyclerView
    private lateinit var editTextSearch: EditText
    private lateinit var buttonAddContact: ImageView
    private lateinit var buttonVoiceSearch: ImageView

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
        loadAllContacts() // Tự động load tất cả contacts khi mở fragment
        
        return root
    }
    
    private fun initViews(root: View) {
        recyclerContactList = root.findViewById(R.id.recycler_contact_list)
        editTextSearch = root.findViewById(R.id.edit_text_search)
        buttonAddContact = root.findViewById(R.id.button_add_contact)
        buttonVoiceSearch = root.findViewById(R.id.button_voice_search)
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
        buttonAddContact.setOnClickListener {
            // TODO: Implement add contact functionality
            Toast.makeText(context, "Add Contact", Toast.LENGTH_SHORT).show()
        }
        
        buttonVoiceSearch.setOnClickListener {
            // TODO: Implement voice search functionality
            Toast.makeText(context, "Voice Search", Toast.LENGTH_SHORT).show()
        }
        
        // Real-time search as user types
        editTextSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                searchContacts()
            }
        })
    }
    
    /**
     * Tự động load tất cả contacts từ tất cả SIM có sẵn
     */
    private fun loadAllContacts() {
        if (checkPermissions() && checkContactPermissions()) {
            try {
                val availableSIMs = simHelper.getAvailableSIMCards()
                allContacts.clear()
                contactList.clear()
                
                // Load contacts từ tất cả SIM
                for (sim in availableSIMs) {
                    val simContacts = contactHelper.getContactsFromSIM(sim.subscriptionId)
                    allContacts.addAll(simContacts)
                }
                
                // Sort contacts alphabetically
                allContacts.sortBy { it.displayName.lowercase() }
                
                // Hiển thị tất cả contacts
                contactList.addAll(allContacts)
                contactAdapter.notifyDataSetChanged()
                
                Toast.makeText(context, "Đã tải ${allContacts.size} liên lạc từ ${availableSIMs.size} SIM", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Log.e("ContactsFragment", "Error loading all contacts", e)
                Toast.makeText(context, "Lỗi khi tải danh sách liên lạc", Toast.LENGTH_SHORT).show()
            }
        } else {
            // Request permissions nếu chưa có
            if (!checkPermissions()) {
                requestPermissions()
            } else if (!checkContactPermissions()) {
                requestContactPermissions()
            }
        }
    }
    
    
    
    
    private fun searchContacts() {
        val query = editTextSearch.text.toString().trim()
        if (query.isEmpty()) {
            // Hiển thị lại tất cả liên lạc
            contactList.clear()
            contactList.addAll(allContacts)
            contactAdapter.notifyDataSetChanged()
        } else {
            // Tìm kiếm trong tất cả contacts đã load
            val searchResults = allContacts.filter { contact ->
                contact.displayName.contains(query, ignoreCase = true) ||
                contact.phoneNumber.contains(query, ignoreCase = true)
            }
            
            contactList.clear()
            contactList.addAll(searchResults)
            contactAdapter.notifyDataSetChanged()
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
            
            // Lưu SIM đã sử dụng cho số này (nếu có)
            if (simId != -1) {
                val availableSIMs = simHelper.getAvailableSIMCards()
                val usedSIM = availableSIMs.find { it.subscriptionId == simId }
                usedSIM?.let { sim ->
                    simHelper.saveCustomSIM(phoneNumber, sim)
                }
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
                    // Tự động load contacts sau khi có quyền SIM
                    loadAllContacts()
                } else {
                    Toast.makeText(context, "Cần quyền truy cập thông tin SIM", Toast.LENGTH_LONG).show()
                }
            }
            REQUEST_CONTACT_PERMISSIONS -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    // Tự động load contacts sau khi có quyền danh bạ
                    loadAllContacts()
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

