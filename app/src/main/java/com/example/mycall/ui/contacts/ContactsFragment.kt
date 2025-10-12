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
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import android.text.TextWatcher
import android.widget.LinearLayout
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.mycall.ui.base.BaseFragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.R
import com.example.mycall.data.contact.Contact
import com.example.mycall.data.contact.ContactHelper
import com.example.mycall.data.contact.ContactCache
import com.example.mycall.data.sim.SIMAccount
import com.example.mycall.data.sim.SIMHelper
import com.example.mycall.data.sim.SIMContactsHelper
import com.example.mycall.ui.contacts.SIMSelectionDialog
import com.example.mycall.call.CallOutgoingManager
import com.example.mycall.ui.adapter.ContactAdapter
import com.example.mycall.ui.contact.ContactDetailActivity
import com.example.mycall.ui.contacts.ContactContextMenu
import com.example.mycall.utils.SoundManager
import com.example.mycall.utils.VibrationManager
import com.example.mycall.ui.contacts.AlphabetScrollHelper

class ContactsFragment : BaseFragment() {

    private lateinit var contactsViewModel: ContactsViewModel
    private lateinit var simHelper: SIMHelper
    private lateinit var contactHelper: ContactHelper
    private lateinit var contactCache: ContactCache
    private lateinit var contactAdapter: ContactAdapter
    private lateinit var callOutgoingManager: CallOutgoingManager
    private lateinit var simContactsHelper: SIMContactsHelper
    private lateinit var alphabetScrollHelper: AlphabetScrollHelper
    private lateinit var soundManager: SoundManager
    private lateinit var vibrationManager: VibrationManager
    private var contactList = mutableListOf<Contact>()
    private var allContacts = mutableListOf<Contact>() // Lưu tất cả contacts để search
    private var currentContextMenu: ContactContextMenu? = null // Lưu context menu hiện tại
    private var isDataLoaded = false // Track nếu data đã được load
    private var needsForceRefresh = false // Track khi cần force refresh
    
    // Các thành phần giao diện người dùng
    private lateinit var recyclerContactList: RecyclerView
    private lateinit var editTextSearch: EditText
    private lateinit var buttonAddContact: LinearLayout
    private lateinit var buttonVoiceSearch: ImageView
    private lateinit var alphabetScrollLayout: LinearLayout
    private lateinit var editModeButtons: LinearLayout
    private lateinit var btnDone: LinearLayout
    private lateinit var btnClear: LinearLayout

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Scope ViewModel theo Activity để giữ state xuyên suốt app lifecycle
        contactsViewModel = ViewModelProvider(requireActivity()).get(ContactsViewModel::class.java)
        simHelper = SIMHelper(requireContext())
        contactHelper = ContactHelper(requireContext())
        contactCache = ContactCache(requireContext())
        callOutgoingManager = CallOutgoingManager(requireContext())
        simContactsHelper = SIMContactsHelper(requireContext())
        soundManager = SoundManager.getInstance(requireContext())
        vibrationManager = VibrationManager.getInstance(requireContext())
        
        val root = inflater.inflate(R.layout.fragment_contacts, container, false)
        
        initViews(root)
        setupRecyclerView()
        setupAlphabetScroll()
        setupClickListeners()
        
        // Chỉ load contacts lần đầu hoặc khi cần force refresh
        if (!isDataLoaded || needsForceRefresh) {
            loadAllContacts()
            needsForceRefresh = false
        } else {
            // Refresh adapter với data đã có sẵn
            contactAdapter.notifyDataSetChanged()
            alphabetScrollHelper.initialize(allContacts, contactAdapter)
        }
        
        return root
    }
    
    private fun initViews(root: View) {
        recyclerContactList = root.findViewById(R.id.recycler_contact_list)
        editTextSearch = root.findViewById(R.id.edit_text_search)
        buttonAddContact = root.findViewById(R.id.button_add_contact)
        buttonVoiceSearch = root.findViewById(R.id.button_voice_search)
        alphabetScrollLayout = root.findViewById(R.id.alphabet_scroll)
        editModeButtons = root.findViewById(R.id.edit_mode_buttons)
        btnDone = root.findViewById(R.id.btn_done)
        btnClear = root.findViewById(R.id.btn_clear)
    }
    
    private fun setupRecyclerView() {
        contactAdapter = ContactAdapter(contactList,
            onCallClick = { contact ->
                makeCall(contact.phoneNumber, contact.simId)
            },
            onFavoriteClick = { contact ->
                toggleFavorite(contact)
            },
            onContactClick = { contact ->
                openContactDetail(contact)
            },
            onContactLongClick = { contact, view ->
                showContextMenu(contact, view)
            }
        )
        
        recyclerContactList.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = contactAdapter
        }
    }
    
    private fun setupAlphabetScroll() {
        alphabetScrollHelper = AlphabetScrollHelper(
            requireContext(),
            recyclerContactList,
            alphabetScrollLayout
        )
        
        // Thêm scroll listener để cập nhật highlight khi user scroll
        recyclerContactList.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                alphabetScrollHelper.updateHighlightBasedOnScroll()
            }
        })
    }
    
    private fun setupClickListeners() {
        buttonAddContact.setOnClickListener {
            // Rung khi nhấn nút add contact
            vibrationManager.vibrateButtonClick()
            // Đánh dấu cần refresh khi quay lại
            needsForceRefresh = true
            // Chuyển tới ứng dụng thêm liên lạc mặc định của điện thoại
            val intent = Intent(Intent.ACTION_INSERT)
            intent.type = "vnd.android.cursor.dir/contact"
            startActivity(intent)
        }
        
        buttonVoiceSearch.setOnClickListener {
            // Rung khi nhấn nút voice search
            vibrationManager.vibrateButtonClick()
            val currentText = editTextSearch.text.toString()
            if (currentText.isNotEmpty()) {
                // Xóa văn bản và ẩn bàn phím
                clearSearchAndHideKeyboard()
            } else {
                // TODO: Triển khai chức năng tìm kiếm bằng giọng nói
                Toast.makeText(context, "Voice Search", Toast.LENGTH_SHORT).show()
            }
        }
        
        // Các nút chế độ chỉnh sửa
        btnDone.setOnClickListener {
            // Rung khi nhấn nút done
            vibrationManager.vibrateButtonClick()
            exitEditMode()
        }
        
        btnClear.setOnClickListener {
            // Rung khi nhấn nút clear
            vibrationManager.vibrateImportantButton()
            clearAllFavorites()
        }
        
        // Tìm kiếm thời gian thực khi người dùng gõ
        editTextSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                // Phát âm thanh click khi người dùng gõ
                if (count > 0) {
                    soundManager.playKeyClickSound()
                }
            }
            override fun afterTextChanged(s: android.text.Editable?) {
                searchContacts()
                updateVoiceSearchButton()
            }
        })
    }
    
    /**
     * Nhóm contacts có cùng tên lại với nhau
     */
    private fun groupContactsByName(contacts: List<Contact>): List<Contact> {
        // Nhóm contacts theo displayName
        val grouped = contacts.groupBy { it.displayName }
        
        return grouped.map { (name, contactList) ->
            if (contactList.size == 1) {
                // Chỉ có 1 số điện thoại
                contactList[0].copy(
                    phoneNumbers = listOf(contactList[0].phoneNumber)
                )
            } else {
                // Nhiều số điện thoại - lấy contact đầu tiên và gộp tất cả số
                val firstContact = contactList[0]
                val allPhoneNumbers = contactList.map { it.phoneNumber }.distinct()
                
                firstContact.copy(
                    phoneNumber = allPhoneNumbers[0], // Số đầu tiên làm số chính
                    phoneNumbers = allPhoneNumbers
                )
            }
        }.sortedBy { it.displayName.lowercase() }
    }
    
    /**
     * Tự động load tất cả contacts từ cache hoặc SIM (tối ưu hóa)
     */
    private fun loadAllContacts() {
        if (checkPermissions() && checkContactPermissions()) {
            try {
                val startTime = System.currentTimeMillis()
                
                // Sử dụng cache để load contacts
                val cachedContacts = contactCache.getAllContacts()
                
                allContacts.clear()
                contactList.clear()
                
                // Nhóm contacts có cùng tên lại với nhau
                val groupedContacts = groupContactsByName(cachedContacts)
                
                // Sắp xếp liên hệ theo thứ tự bảng chữ cái
                allContacts.addAll(groupedContacts.sortedBy { it.displayName.lowercase() })
                
                // Cập nhật trạng thái favorite từ SIM storage
                updateFavoriteStatusFromSIM()
                
                // Hiển thị tất cả liên hệ
                contactList.addAll(allContacts)
                contactAdapter.notifyDataSetChanged()
                
                // Khởi tạo alphabet scroll với danh sách liên hệ
                alphabetScrollHelper.initialize(allContacts, contactAdapter)
                
                // Đánh dấu data đã được load
                isDataLoaded = true
                
                val loadTime = System.currentTimeMillis() - startTime
                val availableSIMs = simHelper.getAvailableSIMCards()
                
                Log.d("ContactsFragment", "Loaded ${allContacts.size} contacts in ${loadTime}ms from ${availableSIMs.size} SIM(s)")
                Toast.makeText(context, "Loaded ${allContacts.size} contacts from ${availableSIMs.size} SIM(s) (${loadTime}ms)", Toast.LENGTH_SHORT).show()
                
            } catch (e: Exception) {
                Log.e("ContactsFragment", "Error loading all contacts", e)
                Toast.makeText(context, "Error loading contact list", Toast.LENGTH_SHORT).show()
            }
        } else {
            // Yêu cầu quyền nếu chưa có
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
            // Hiển thị lại tất cả liên hệ từ cache
            contactList.clear()
            contactList.addAll(allContacts)
            contactAdapter.notifyDataSetChanged()
            
            // Cập nhật alphabet scroll với tất cả contacts
            alphabetScrollHelper.updateContacts(allContacts)
        } else {
            // Tìm kiếm trong allContacts đã được nhóm
            val searchResults = allContacts.filter { contact ->
                contact.displayName.contains(query, ignoreCase = true) ||
                contact.phoneNumber.contains(query, ignoreCase = true) ||
                contact.getAllPhoneNumbers().any { it.contains(query, ignoreCase = true) }
            }
            
            contactList.clear()
            contactList.addAll(searchResults)
            contactAdapter.notifyDataSetChanged()
            
            // Cập nhật alphabet scroll với kết quả search
            alphabetScrollHelper.updateContacts(searchResults)
        }
    }
    
    private fun makeCall(phoneNumber: String, simId: Int) {
        if (checkCallPermission()) {
            // Kiểm tra có thể thực hiện cuộc gọi không
            if (!callOutgoingManager.canMakeCall(phoneNumber)) {
                val error = callOutgoingManager.getCallError(phoneNumber)
                Toast.makeText(context, error ?: "Unable to make call", Toast.LENGTH_SHORT).show()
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
                dialog.show(parentFragmentManager, "sim_selection_contact")
            }
        } else {
            requestCallPermission()
        }
    }
    
    /**
     * Thực hiện cuộc gọi với SIM đã chọn
     */
    private fun performCall(phoneNumber: String, simAccount: SIMAccount) {
        try {
            Log.d("ContactsFragment", "Making call to: $phoneNumber with SIM: ${simAccount.displayName}")
            
            val success = callOutgoingManager.makeOutgoingCall(
                phoneNumber = phoneNumber,
                callerDisplayName = null,
                simAccount = simAccount
            )
            
            if (success) {
                Log.d("ContactsFragment", "Call initiated successfully")
                // Lưu SIM đã sử dụng cho số này
                simHelper.saveCustomSIM(phoneNumber, simAccount)
                // Refresh RecentsFragment nếu có để cập nhật danh sách cuộc gọi
                refreshRecentsFragmentIfNeeded()
            } else {
                Toast.makeText(context, "Unable to make call", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Log.e("ContactsFragment", "Error making call", e)
            Toast.makeText(context, "Error making call: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    /**
     * Refresh RecentsFragment nếu nó đang được hiển thị
     */
    private fun refreshRecentsFragmentIfNeeded() {
        try {
            val activity = requireActivity()
            if (activity is com.example.mycall.MainActivity) {
                // Sử dụng phương thức từ MainActivity để refresh RecentsFragment
                activity.refreshRecentsFragmentIfNeeded()
            }
        } catch (e: Exception) {
            // Ignore errors - không quan trọng nếu không thể refresh
            android.util.Log.d("ContactsFragment", "Could not refresh RecentsFragment", e)
        }
    }
    
    private fun toggleFavorite(contact: Contact) {
        val wasFavorite = contact.isFavorite
        val newFavoriteStatus = !wasFavorite
        
        // BƯỚC 1: Cập nhật UI ngay lập tức (immediate visual feedback)
        val contactIndex = contactList.indexOfFirst { it.phoneNumber == contact.phoneNumber }
        val allContactIndex = allContacts.indexOfFirst { it.phoneNumber == contact.phoneNumber }
        
        if (contactIndex != -1) {
            contactList[contactIndex] = contact.copy(isFavorite = newFavoriteStatus)
            contactAdapter.notifyItemChanged(contactIndex)
        }
        
        if (allContactIndex != -1) {
            allContacts[allContactIndex] = contact.copy(isFavorite = newFavoriteStatus)
        }
        
        // BƯỚC 2: Thực hiện storage operations trong background thread
        Thread {
            try {
                if (newFavoriteStatus) {
                    simContactsHelper.markContactAsFavorite(contact.phoneNumber)
                } else {
                    simContactsHelper.unmarkContactAsFavorite(contact.phoneNumber)
                }
            } catch (e: Exception) {
                // Nếu có lỗi, rollback UI changes
                activity?.runOnUiThread {
                    if (contactIndex != -1) {
                        contactList[contactIndex] = contact.copy(isFavorite = wasFavorite)
                        contactAdapter.notifyItemChanged(contactIndex)
                    }
                    if (allContactIndex != -1) {
                        allContacts[allContactIndex] = contact.copy(isFavorite = wasFavorite)
                    }
                    Toast.makeText(context, "Error updating favorite status", Toast.LENGTH_SHORT).show()
                }
                return@Thread
            }
            
            // BƯỚC 3: Hiển thị thông báo thành công
            activity?.runOnUiThread {
                val message = if (newFavoriteStatus) {
                    "Added ${contact.displayName} to favorites"
                } else {
                    "Removed ${contact.displayName} from favorites"
                }
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        }.start()
    }
    
    private fun openContactDetail(contact: Contact) {
        val intent = Intent(requireContext(), ContactDetailActivity::class.java)
        intent.putExtra(ContactDetailActivity.EXTRA_CONTACT_NAME, contact.displayName)
        intent.putExtra(ContactDetailActivity.EXTRA_CONTACT_PHONE, contact.phoneNumber)
        // Truyền tất cả số điện thoại
        intent.putStringArrayListExtra(
            ContactDetailActivity.EXTRA_CONTACT_PHONE_NUMBERS, 
            ArrayList(contact.getAllPhoneNumbers())
        )
        intent.putExtra(ContactDetailActivity.EXTRA_CONTACT_SIM_ID, contact.simId)
        intent.putExtra(ContactDetailActivity.EXTRA_CONTACT_SIM_NAME, contact.simName)
        intent.putExtra(ContactDetailActivity.EXTRA_CONTACT_EMAIL, contact.email ?: "")
        intent.putExtra(ContactDetailActivity.EXTRA_CONTACT_FAVORITE, contact.isFavorite)
        intent.putExtra(ContactDetailActivity.EXTRA_CONTACT_NOTE, contact.note)
        intent.putExtra(ContactDetailActivity.EXTRA_CONTACT_EMERGENCY, contact.isEmergency)
        intent.putExtra(ContactDetailActivity.EXTRA_CONTACT_BLOCKED, contact.isBlocked)
        startActivityForResult(intent, REQUEST_CONTACT_DETAIL)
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
                    // Refresh cache và load contacts sau khi có quyền SIM
                    contactCache.refreshCache()
                    needsForceRefresh = true
                    loadAllContacts()
                } else {
                    Toast.makeText(context, "SIM information access permission required", Toast.LENGTH_SHORT).show()
                }
            }
            REQUEST_CONTACT_PERMISSIONS -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    // Refresh cache và load contacts sau khi có quyền danh bạ
                    contactCache.refreshCache()
                    needsForceRefresh = true
                    loadAllContacts()
                } else {
                    Toast.makeText(context, "Contacts access permission required", Toast.LENGTH_SHORT).show()
                }
            }
            REQUEST_CALL_PERMISSION -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    // Quyền được cấp, người dùng có thể thực hiện cuộc gọi ngay bây giờ
                } else {
                    Toast.makeText(context, "Phone permission required", Toast.LENGTH_SHORT).show()
                }
            }
            REQUEST_WRITE_CONTACTS_PERMISSION -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(context, "Write contacts permission granted", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Write contacts permission is required to delete contact", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQUEST_CONTACT_DETAIL -> {
                if (resultCode == android.app.Activity.RESULT_OK) {
                    val phoneNumber = data?.getStringExtra("phone_number")
                    
                    // Kiểm tra xem có thay đổi trạng thái yêu thích không
                    val favoriteChanged = data?.getBooleanExtra("favorite_changed", false) ?: false
                    val newFavoriteStatus = data?.getBooleanExtra("new_favorite_status", false) ?: false
                    
                    // Kiểm tra xem có thay đổi trạng thái chặn không
                    val blockChanged = data?.getBooleanExtra("block_changed", false) ?: false
                    val newBlockStatus = data?.getBooleanExtra("new_block_status", false) ?: false
                    
                    if (phoneNumber != null) {
                        if (favoriteChanged) {
                            // Cập nhật UI ngay lập tức cho contact cụ thể
                            updateContactFavoriteStatus(phoneNumber, newFavoriteStatus)
                        }
                        
                        if (blockChanged) {
                            // Cập nhật UI ngay lập tức cho block status
                            updateContactBlockStatus(phoneNumber, newBlockStatus)
                        }
                    }
                }
            }
        }
    }
    
    private fun updateContactFavoriteStatus(phoneNumber: String, newFavoriteStatus: Boolean) {
        // Cập nhật trong danh sách liên hệ (danh sách hiển thị)
        val contactIndex = contactList.indexOfFirst { it.phoneNumber == phoneNumber }
        if (contactIndex != -1) {
            contactList[contactIndex] = contactList[contactIndex].copy(isFavorite = newFavoriteStatus)
            contactAdapter.notifyItemChanged(contactIndex)
        }
        
        // Cập nhật trong tất cả liên hệ (danh sách gốc)
        val allContactIndex = allContacts.indexOfFirst { it.phoneNumber == phoneNumber }
        if (allContactIndex != -1) {
            allContacts[allContactIndex] = allContacts[allContactIndex].copy(isFavorite = newFavoriteStatus)
        }
    }
    
    private fun updateContactBlockStatus(phoneNumber: String, newBlockStatus: Boolean) {
        // Cập nhật trong danh sách liên hệ (danh sách hiển thị)
        val contactIndex = contactList.indexOfFirst { it.phoneNumber == phoneNumber }
        if (contactIndex != -1) {
            contactList[contactIndex] = contactList[contactIndex].copy(isBlocked = newBlockStatus)
            contactAdapter.notifyItemChanged(contactIndex)
        }
        
        // Cập nhật trong tất cả liên hệ (danh sách gốc)
        val allContactIndex = allContacts.indexOfFirst { it.phoneNumber == phoneNumber }
        if (allContactIndex != -1) {
            allContacts[allContactIndex] = allContacts[allContactIndex].copy(isBlocked = newBlockStatus)
        }
    }
    
    private fun updateVoiceSearchButton() {
        val hasText = editTextSearch.text.toString().isNotEmpty()
        if (hasText) {
            // Hiển thị biểu tượng xóa khi có văn bản
            buttonVoiceSearch.setImageResource(R.drawable.ic_delete)
        } else {
            // Hiển thị biểu tượng mic khi không có văn bản
            buttonVoiceSearch.setImageResource(R.drawable.ic_mic)
        }
    }
    
    private fun clearSearchAndHideKeyboard() {
        // Xóa văn bản tìm kiếm
        editTextSearch.setText("")
        
        // Ẩn bàn phím
        val inputMethodManager = ContextCompat.getSystemService(requireContext(), InputMethodManager::class.java)
        inputMethodManager?.hideSoftInputFromWindow(editTextSearch.windowToken, 0)
        
        // Xóa focus khỏi EditText
        editTextSearch.clearFocus()
    }
    
    private fun showContextMenu(contact: Contact, anchorView: android.view.View) {
        // Dismiss context menu cũ (nếu có) trước khi hiển thị menu mới
        currentContextMenu?.dismiss()
        
        // Tạo context menu mới
        val contextMenu = ContactContextMenu(
            context = requireContext(),
            contact = contact,
            onContactDeleted = {
                // Làm mới danh sách liên hệ sau khi xóa
                contactCache.refreshCache()
                needsForceRefresh = true
                loadAllContacts()
            },
            onDismiss = {
                // Xóa reference khi context menu bị đóng
                currentContextMenu = null
            }
        )
        
        // Lưu reference để có thể dismiss sau này
        currentContextMenu = contextMenu
        
        // Hiển thị context menu
        contextMenu.show(anchorView)
    }
    
    /**
     * Cập nhật trạng thái favorite từ SIM storage
     */
    private fun updateFavoriteStatusFromSIM() {
        for (i in allContacts.indices) {
            val contact = allContacts[i]
            val isFavoriteFromSIM = simContactsHelper.isContactFavorite(contact.phoneNumber)
            if (isFavoriteFromSIM != contact.isFavorite) {
                allContacts[i] = contact.copy(isFavorite = isFavoriteFromSIM)
            }
        }
    }
    
    /**
     * Thoát khỏi chế độ edit
     */
    private fun exitEditMode() {
        buttonAddContact.visibility = View.VISIBLE
        editModeButtons.visibility = View.GONE
        // TODO: Thêm logic để thoát chế độ chỉnh sửa nếu cần
    }
    
    /**
     * Xóa tất cả favorites
     */
    private fun clearAllFavorites() {
        // TODO: Triển khai chức năng xóa tất cả yêu thích
        Toast.makeText(context, "Clear all favorites", Toast.LENGTH_SHORT).show()
    }
    
    override fun onResume() {
        super.onResume()
        // Khi quay lại từ add contact hoặc các activity khác
        // Kiểm tra xem có cần refresh contacts không
        if (needsForceRefresh && checkPermissions() && checkContactPermissions()) {
            contactCache.refreshCache()
            loadAllContacts()
        }
    }
    
    override fun getMainContentView(): View? {
        return view?.findViewById<RecyclerView>(R.id.recycler_contact_list)?.parent as? FrameLayout
    }
    
    companion object {
        private const val REQUEST_PERMISSIONS = 1001
        private const val REQUEST_CONTACT_PERMISSIONS = 1002
        private const val REQUEST_CALL_PERMISSION = 1003
        private const val REQUEST_WRITE_CONTACTS_PERMISSION = 1004
        private const val REQUEST_CONTACT_DETAIL = 1005
    }
}

