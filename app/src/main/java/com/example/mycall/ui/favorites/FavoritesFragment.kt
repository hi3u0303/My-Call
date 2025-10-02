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
import com.example.mycall.ui.contact.ContactDetailActivity
import com.example.mycall.ui.contacts.AlphabetScrollHelper

class FavoritesFragment : BaseFragment() {

    private var _binding: FragmentFavoritesBinding? = null
    private val binding get() = _binding!!

    private lateinit var favoritesViewModel: FavoritesViewModel
    private lateinit var favoritesAdapter: FavoritesAdapter
    private lateinit var alphabetScrollHelper: AlphabetScrollHelper
    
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
                val isFavorite = intent.getBooleanExtra("is_favorite", false)
                
                if (contactName != null && contactPhone != null) {
                    val contact = Contact(
                        id = 0, // We don't have the actual ID
                        displayName = contactName,
                        phoneNumber = contactPhone,
                        simId = contactSimId,
                        simName = contactSimName,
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
        
        // Set context for SIM contacts helper
        favoritesViewModel.setContext(requireContext())

        _binding = FragmentFavoritesBinding.inflate(inflater, container, false)
        val root: View = binding.root

        setupRecyclerView()
        setupAlphabetScroll()
        setupClickListeners()
        observeViewModel()

        // Load favorites when fragment is created
        favoritesViewModel.loadFavorites()

        return root
    }

    override fun onResume() {
        super.onResume()
        // Register broadcast receiver with RECEIVER_NOT_EXPORTED for Android 13+
        val filter = IntentFilter("com.example.mycall.FAVORITES_CHANGED")
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            requireContext().registerReceiver(favoritesChangeReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            requireContext().registerReceiver(favoritesChangeReceiver, filter)
        }
    }

    override fun onPause() {
        super.onPause()
        // Unregister broadcast receiver
        try {
            requireContext().unregisterReceiver(favoritesChangeReceiver)
        } catch (e: IllegalArgumentException) {
            // Receiver was not registered
        }
    }

    private fun setupRecyclerView() {
        favoritesAdapter = FavoritesAdapter(
            favorites = emptyList(),
            onInfoClick = { contact -> handleInfoClick(contact) },
            onRemoveFavoriteClick = { contact -> showRemoveFavoriteDialog(contact) }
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
        
        // Add scroll listener to update highlight when user scrolls
        binding.recyclerViewFavorites.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                alphabetScrollHelper.updateHighlightBasedOnScroll()
            }
        })
    }

    private fun setupClickListeners() {
        // Edit button functionality
        binding.btnEdit.setOnClickListener {
            // TODO: Implement edit mode functionality
            android.widget.Toast.makeText(context, "Edit mode - Navigate to contacts to add favorites", android.widget.Toast.LENGTH_SHORT).show()
        }
        
        // Done button functionality (when in edit mode)
        binding.btnDone.setOnClickListener {
            // TODO: Exit edit mode
            android.widget.Toast.makeText(context, "Done editing", android.widget.Toast.LENGTH_SHORT).show()
        }
        
        // Clear button functionality (when in edit mode)
        binding.btnClear.setOnClickListener {
            // TODO: Clear all favorites with confirmation
            android.widget.Toast.makeText(context, "Clear all favorites", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    private fun observeViewModel() {
        favoritesViewModel.favorites.observe(viewLifecycleOwner) { favorites ->
            // Sort favorites alphabetically for alphabet scroll
            val sortedFavorites = favorites.sortedBy { it.displayName.lowercase() }
            
            favoritesAdapter.updateFavorites(sortedFavorites)
            updateEmptyState(sortedFavorites.isEmpty())
            
            // Initialize or update alphabet scroll with sorted favorites
            if (sortedFavorites.isNotEmpty()) {
                alphabetScrollHelper.initialize(sortedFavorites, favoritesAdapter)
            } else {
                alphabetScrollHelper.updateContacts(emptyList())
            }
        }

        favoritesViewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            // TODO: Show/hide loading indicator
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
                // Remove from favorites
                favoritesViewModel.removeFromFavorites(contact)
                android.widget.Toast.makeText(context, "Removed ${contact.displayName} from favorites", android.widget.Toast.LENGTH_SHORT).show()
            },
            onCancelClick = {
                // Do nothing, dialog will dismiss automatically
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

    // Public method to add contact to favorites (called from other fragments)
    fun addToFavorites(contact: Contact) {
        favoritesViewModel.addToFavorites(contact)
    }

    // Public method to remove contact from favorites (called from other fragments)
    fun removeFromFavorites(contact: Contact) {
        favoritesViewModel.removeFromFavorites(contact)
    }
}
