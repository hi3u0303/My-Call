package com.example.mycall.ui.favorites

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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

class FavoritesFragment : BaseFragment() {

    private var _binding: FragmentFavoritesBinding? = null
    private val binding get() = _binding!!

    private lateinit var favoritesViewModel: FavoritesViewModel
    private lateinit var favoritesAdapter: FavoritesAdapter
    private lateinit var alphabetScrollHelper: AlphabetScrollHelper
    private lateinit var contactCache: ContactCache
    private lateinit var simHelper: SIMHelper
    private lateinit var simContactsHelper: SIMContactsHelper
    private var currentContextMenu: ContactContextMenu? = null // Lưu context menu hiện tại
    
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
            onContactLongClick = { contact, view -> showContextMenu(contact, view) }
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
        // Chức năng nút chỉnh sửa
        binding.btnEdit.setOnClickListener {
            // TODO: Triển khai chức năng chế độ chỉnh sửa
            android.widget.Toast.makeText(context, "Edit mode - Navigate to contacts to add favorites", android.widget.Toast.LENGTH_SHORT).show()
        }
        
        // Chức năng nút hoàn thành (khi ở chế độ chỉnh sửa)
        binding.btnDone.setOnClickListener {
            // TODO: Thoát chế độ chỉnh sửa
            android.widget.Toast.makeText(context, "Done editing", android.widget.Toast.LENGTH_SHORT).show()
        }
        
        // Chức năng nút xóa (khi ở chế độ chỉnh sửa)
        binding.btnClear.setOnClickListener {
            // TODO: Xóa tất cả yêu thích với xác nhận
            android.widget.Toast.makeText(context, "Clear all favorites", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    private fun observeViewModel() {
        favoritesViewModel.favorites.observe(viewLifecycleOwner) { favorites ->
            // Sắp xếp yêu thích theo thứ tự bảng chữ cái cho alphabet scroll
            val sortedFavorites = favorites.sortedBy { it.displayName.lowercase() }
            
            favoritesAdapter.updateFavorites(sortedFavorites)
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
}
