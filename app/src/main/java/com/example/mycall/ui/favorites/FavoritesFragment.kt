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
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mycall.databinding.FragmentFavoritesBinding
import com.example.mycall.data.contact.Contact
import com.example.mycall.ui.contact.ContactDetailActivity

class FavoritesFragment : Fragment() {

    private var _binding: FragmentFavoritesBinding? = null
    private val binding get() = _binding!!

    private lateinit var favoritesViewModel: FavoritesViewModel
    private lateinit var favoritesAdapter: FavoritesAdapter
    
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
            onCallClick = { contact -> handleCallClick(contact) },
            onInfoClick = { contact -> handleInfoClick(contact) },
            onRemoveFavoriteClick = { contact -> handleRemoveFavoriteClick(contact) }
        )

        binding.recyclerViewFavorites.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = favoritesAdapter
        }
    }

    private fun setupClickListeners() {
        binding.buttonAddFavorite.setOnClickListener {
            // TODO: Navigate to contacts to add favorites
            // For now, just show a message
            android.widget.Toast.makeText(context, "Navigate to contacts to add favorites", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    private fun observeViewModel() {
        favoritesViewModel.favorites.observe(viewLifecycleOwner) { favorites ->
            favoritesAdapter.updateFavorites(favorites)
            updateEmptyState(favorites.isEmpty())
        }

        favoritesViewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            // TODO: Show/hide loading indicator
        }
    }

    private fun handleCallClick(contact: Contact) {
        // TODO: Implement call functionality
        android.widget.Toast.makeText(context, "Calling ${contact.displayName}", android.widget.Toast.LENGTH_SHORT).show()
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

    private fun handleRemoveFavoriteClick(contact: Contact) {
        favoritesViewModel.removeFromFavorites(contact)
        android.widget.Toast.makeText(context, "Removed ${contact.displayName} from favorites", android.widget.Toast.LENGTH_SHORT).show()
    }

    private fun updateEmptyState(isEmpty: Boolean) {
        binding.layoutEmptyState.visibility = if (isEmpty) View.VISIBLE else View.GONE
        binding.recyclerViewFavorites.visibility = if (isEmpty) View.GONE else View.VISIBLE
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
