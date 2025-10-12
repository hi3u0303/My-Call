package com.example.mycall.ui.favorites

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.mycall.ui.base.BaseFragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.databinding.FragmentFavoritesBinding
import com.example.mycall.data.contact.Contact
import com.example.mycall.data.contact.ContactCache
import com.example.mycall.data.sim.SIMHelper
import com.example.mycall.data.sim.SIMContactsHelper
import com.example.mycall.ui.contact.ContactDetailActivity
import com.example.mycall.ui.contacts.AlphabetScrollHelper
import com.example.mycall.ui.contacts.ContactContextMenu
import com.example.mycall.utils.SoundManager
import com.example.mycall.utils.VibrationManager

class FavoritesFragment : BaseFragment() {

    private var _binding: FragmentFavoritesBinding? = null
    private val binding get() = _binding!!

    private lateinit var favoritesViewModel: FavoritesViewModel
    private lateinit var favoritesAdapter: FavoritesAdapter
    private lateinit var alphabetScrollHelper: AlphabetScrollHelper
    private lateinit var contactCache: ContactCache
    private lateinit var simHelper: SIMHelper
    private lateinit var simContactsHelper: SIMContactsHelper
    private lateinit var soundManager: SoundManager
    private lateinit var vibrationManager: VibrationManager
    private var currentContextMenu: ContactContextMenu? = null // Lưu context menu hiện tại
    private var allFavorites = listOf<Contact>() // Lưu tất cả favorites để search
    private var isEditMode = false
    
    private val favoritesChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "com.example.mycall.FAVORITES_CHANGED") {
                val contactName = intent.getStringExtra("contact_name")
                val contactPhone = intent.getStringExtra("contact_phone")
                val contactSimId = intent.getIntExtra("contact_sim_id", -1)
                val contactSimName = intent.getStringExtra("contact_sim_name") ?: ""
                val contactEmail = intent.getStringExtra("contact_email")
                val contactFavorite = intent.getBooleanExtra("contact_favorite", false)
                val contactNote = intent.getStringExtra("contact_note")
                val contactEmergency = intent.getBooleanExtra("contact_emergency", false)
                val contactBlocked = intent.getBooleanExtra("contact_blocked", false)
                val contactPhotoUri = intent.getStringExtra("contact_photo_uri")
                val isFavorite = intent.getBooleanExtra("is_favorite", false)
                
                if (contactName != null && contactPhone != null) {
                    val contact = Contact(
                        id = 0, // Chúng ta không có ID thực tế
                        displayName = contactName,
                        phoneNumber = contactPhone,
                        simId = contactSimId,
                        simName = contactSimName,
                        photoUri = contactPhotoUri,
                        email = contactEmail,
                        isFavorite = contactFavorite,
                        note = contactNote,
                        isEmergency = contactEmergency,
                        isBlocked = contactBlocked
                    )
                    
                    if (isFavorite) {
                        favoritesViewModel.addToFavorites(contact)
                    } else {
                        favoritesViewModel.removeFromFavorites(contact)
                    }
                }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        favoritesViewModel = ViewModelProvider(this).get(FavoritesViewModel::class.java)
        
        // Đặt context cho SIM contacts helper
        favoritesViewModel.setContext(requireContext())
        
        // Khởi tạo các lớp helper
        contactCache = ContactCache(requireContext())
        simHelper = SIMHelper(requireContext())
        simContactsHelper = SIMContactsHelper(requireContext())
        soundManager = SoundManager.getInstance(requireContext())
        vibrationManager = VibrationManager.getInstance(requireContext())

        _binding = FragmentFavoritesBinding.inflate(inflater, container, false)
        val root: View = binding.root

        setupRecyclerView()
        setupAlphabetScroll()
        setupClickListeners()
        observeViewModel()

        // Tải yêu thích khi fragment được tạo
        favoritesViewModel.loadFavorites()

        return root
    }

    override fun onResume() {
        super.onResume()
        // Đăng ký broadcast receiver với RECEIVER_NOT_EXPORTED cho Android 13+
        val filter = IntentFilter("com.example.mycall.FAVORITES_CHANGED")
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            requireContext().registerReceiver(favoritesChangeReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            requireContext().registerReceiver(favoritesChangeReceiver, filter)
        }
    }

    override fun onPause() {
        super.onPause()
        // Hủy đăng ký broadcast receiver
        try {
            requireContext().unregisterReceiver(favoritesChangeReceiver)
        } catch (e: IllegalArgumentException) {
            // Receiver chưa được đăng ký
        }
    }

    private fun setupRecyclerView() {
        favoritesAdapter = FavoritesAdapter(
            favorites = emptyList(),
            onInfoClick = { contact -> handleInfoClick(contact) },
            onRemoveFavoriteClick = { contact -> showRemoveFavoriteDialog(contact) },
            onContactLongClick = { contact, view -> showContextMenu(contact, view) },
            onDeleteClick = { contact -> showDeleteFavoriteDialog(contact) }
        )

        binding.recyclerViewFavorites.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = favoritesAdapter
        }
    }

    private fun setupAlphabetScroll() {
        alphabetScrollHelper = AlphabetScrollHelper(
            requireContext(),
            binding.recyclerViewFavorites,
            binding.alphabetScroll
        )
        
        // Thêm scroll listener để cập nhật highlight khi người dùng cuộn
        binding.recyclerViewFavorites.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                alphabetScrollHelper.updateHighlightBasedOnScroll()
            }
        })
    }

    private fun setupClickListeners() {
        // Edit button
        binding.btnEdit.setOnClickListener {
            vibrationManager.vibrateButtonClick()
            enterEditMode()
        }
        
        // Done button
        binding.btnDone.setOnClickListener {
            vibrationManager.vibrateButtonClick()
            exitEditMode()
        }
        
        // Clear button
        binding.btnClear.setOnClickListener {
            vibrationManager.vibrateImportantButton()
            showClearAllFavoritesDialog()
        }
        
        // Voice search button - double as clear button when text exists
        binding.buttonVoiceSearch.setOnClickListener {
            val currentText = binding.editTextSearch.text.toString()
            if (currentText.isNotEmpty()) {
                // Clear search when has text
                binding.editTextSearch.setText("")
                // Ẩn bàn phím
                hideKeyboard()
            } else {
                // Voice search when no text
                android.widget.Toast.makeText(context, "Voice search not implemented yet", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        
        // Search EditText
        binding.editTextSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                // Phát âm thanh click khi người dùng gõ
                if (count > 0) {
                    soundManager.playKeyClickSound()
                }
                searchFavorites(s?.toString() ?: "")
                updateVoiceSearchButton()
            }
            
            override fun afterTextChanged(s: Editable?) {}
        })
    }
    
    private fun searchFavorites(query: String) {
        val trimmedQuery = query.trim()
        if (trimmedQuery.isEmpty()) {
            // Show all favorites
            favoritesAdapter.updateFavorites(allFavorites)
            alphabetScrollHelper.updateContacts(allFavorites)
        } else {
            // Filter favorites based on query
            val filteredFavorites = allFavorites.filter { contact ->
                contact.displayName.contains(trimmedQuery, ignoreCase = true) ||
                contact.phoneNumber.contains(trimmedQuery, ignoreCase = true)
            }
            favoritesAdapter.updateFavorites(filteredFavorites)
            alphabetScrollHelper.updateContacts(filteredFavorites)
        }
    }
    
    private fun updateVoiceSearchButton() {
        val hasText = binding.editTextSearch.text.toString().isNotEmpty()
        if (hasText) {
            // Hiển thị biểu tượng xóa khi có văn bản
            binding.buttonVoiceSearch.setImageResource(com.example.mycall.R.drawable.ic_delete)
        } else {
            // Hiển thị biểu tượng mic khi không có văn bản
            binding.buttonVoiceSearch.setImageResource(com.example.mycall.R.drawable.ic_mic)
        }
    }

    private fun observeViewModel() {
        favoritesViewModel.favorites.observe(viewLifecycleOwner) { favorites ->
            // Sắp xếp yêu thích theo thứ tự bảng chữ cái cho alphabet scroll
            val sortedFavorites = favorites.sortedBy { it.displayName.lowercase() }
            
            // Lưu tất cả favorites để search
            allFavorites = sortedFavorites
            
            // Apply search filter if has search query
            val searchQuery = binding.editTextSearch.text.toString()
            if (searchQuery.isNotEmpty()) {
                searchFavorites(searchQuery)
            } else {
                favoritesAdapter.updateFavorites(sortedFavorites)
            }
            
            updateEmptyState(sortedFavorites.isEmpty())
            
            // Khởi tạo hoặc cập nhật alphabet scroll với yêu thích đã sắp xếp
            if (sortedFavorites.isNotEmpty()) {
                alphabetScrollHelper.initialize(sortedFavorites, favoritesAdapter)
            } else {
                alphabetScrollHelper.updateContacts(emptyList())
            }
        }

        favoritesViewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            // TODO: Hiển thị/ẩn chỉ báo tải
        }
    }

    private fun handleInfoClick(contact: Contact) {
        val intent = Intent(context, ContactDetailActivity::class.java).apply {
            putExtra(ContactDetailActivity.EXTRA_CONTACT_NAME, contact.displayName)
            putExtra(ContactDetailActivity.EXTRA_CONTACT_PHONE, contact.phoneNumber)
            putExtra(ContactDetailActivity.EXTRA_CONTACT_SIM_ID, contact.simId)
            putExtra(ContactDetailActivity.EXTRA_CONTACT_SIM_NAME, contact.simName)
            putExtra(ContactDetailActivity.EXTRA_CONTACT_EMAIL, contact.email)
            putExtra(ContactDetailActivity.EXTRA_CONTACT_FAVORITE, contact.isFavorite)
            putExtra(ContactDetailActivity.EXTRA_CONTACT_NOTE, contact.note)
            putExtra(ContactDetailActivity.EXTRA_CONTACT_EMERGENCY, contact.isEmergency)
            putExtra(ContactDetailActivity.EXTRA_CONTACT_BLOCKED, contact.isBlocked)
        }
        startActivity(intent)
    }

    private fun updateEmptyState(isEmpty: Boolean) {
        binding.emptyStateLayout.visibility = if (isEmpty) View.VISIBLE else View.GONE
        binding.recyclerViewFavorites.visibility = if (isEmpty) View.GONE else View.VISIBLE
    }

    private fun showRemoveFavoriteDialog(contact: Contact) {
        val dialog = RemoveFavoriteConfirmationDialog(
            context = requireContext(),
            contactName = contact.displayName,
            onRemoveClick = {
                // Xóa khỏi yêu thích
                favoritesViewModel.removeFromFavorites(contact)
                android.widget.Toast.makeText(context, "Removed ${contact.displayName} from favorites", android.widget.Toast.LENGTH_SHORT).show()
            },
            onCancelClick = {
                // Không làm gì, dialog sẽ tự động đóng
            }
        )
        
        dialog.show()
    }

    private fun enterEditMode() {
        isEditMode = true
        favoritesAdapter.setEditMode(true)
        
        // Hide Edit button, show Done and Clear buttons
        binding.btnEdit.visibility = View.GONE
        binding.editModeButtons.visibility = View.VISIBLE
    }
    
    private fun exitEditMode() {
        isEditMode = false
        favoritesAdapter.setEditMode(false)
        
        // Show Edit button, hide Done and Clear buttons
        binding.btnEdit.visibility = View.VISIBLE
        binding.editModeButtons.visibility = View.GONE
    }
    
    private fun showDeleteFavoriteDialog(contact: Contact) {
        val dialog = RemoveFavoriteConfirmationDialog(
            context = requireContext(),
            contactName = contact.displayName,
            onRemoveClick = {
                performDeleteFavorite(contact)
            },
            onCancelClick = { /* Do nothing */ }
        )
        dialog.show()
    }
    
    private fun showClearAllFavoritesDialog() {
        val message = "Do you want to remove all favorites?"
        
        val dialog = androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Clear All Favorites")
            .setMessage(message)
            .setPositiveButton("Clear") { _, _ ->
                performClearAllFavorites()
            }
            .setNegativeButton("Cancel", null)
            .create()
        dialog.show()
    }
    
    private fun performDeleteFavorite(contact: Contact) {
        favoritesViewModel.removeFromFavorites(contact)
        android.widget.Toast.makeText(
            context, 
            "Removed ${contact.displayName} from favorites", 
            android.widget.Toast.LENGTH_SHORT
        ).show()
    }
    
    private fun performClearAllFavorites() {
        val allFavorites = favoritesAdapter.getFavorites()
        allFavorites.forEach { contact ->
            favoritesViewModel.removeFromFavorites(contact)
        }
        
        exitEditMode()
        android.widget.Toast.makeText(
            context, 
            "All favorites have been removed", 
            android.widget.Toast.LENGTH_SHORT
        ).show()
    }

    override fun getMainContentView(): View? {
        return _binding?.favoritesContainer
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    // Phương thức công khai để thêm liên hệ vào yêu thích (được gọi từ các fragment khác)
    fun addToFavorites(contact: Contact) {
        favoritesViewModel.addToFavorites(contact)
    }

    // Phương thức công khai để xóa liên hệ khỏi yêu thích (được gọi từ các fragment khác)
    fun removeFromFavorites(contact: Contact) {
        favoritesViewModel.removeFromFavorites(contact)
    }
    
    private fun showContextMenu(contact: Contact, anchorView: android.view.View) {
        // Dismiss context menu cũ (nếu có) trước khi hiển thị menu mới
        currentContextMenu?.dismiss()
        
        // Tạo context menu mới
        val contextMenu = ContactContextMenu(
            context = requireContext(),
            contact = contact,
            onContactDeleted = {
                // XÓA contact khỏi favorites trước
                favoritesViewModel.removeFromFavorites(contact)
                
                // Sau đó làm mới cache (nếu cần)
                contactCache.refreshCache()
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
     * Ẩn bàn phím
     */
    private fun hideKeyboard() {
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager
        imm?.hideSoftInputFromWindow(binding.editTextSearch.windowToken, 0)
        binding.editTextSearch.clearFocus()
    }
}
