package com.example.mycall.ui.favorites

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.mycall.data.contact.Contact
import com.example.mycall.data.sim.SIMContactsHelper
import com.example.mycall.data.sim.SIMContactsHelper.Companion.normalizePhoneNumber

class FavoritesViewModel : ViewModel() {

    private val _favorites = MutableLiveData<List<Contact>>().apply {
        value = emptyList()
    }
    val favorites: LiveData<List<Contact>> = _favorites

    private val _isLoading = MutableLiveData<Boolean>().apply {
        value = false
    }
    val isLoading: LiveData<Boolean> = _isLoading

    private var simContactsHelper: SIMContactsHelper? = null

    fun setContext(context: Context) {
        simContactsHelper = SIMContactsHelper(context)
    }

    fun loadFavorites() {
        _isLoading.value = true
        
        simContactsHelper?.let { helper ->
            try {
                // Load favorites from SIM and sync with local storage
                val favoriteContacts = helper.syncFavoritesWithSIM()
                _favorites.value = favoriteContacts
            } catch (e: Exception) {
                android.util.Log.e("FavoritesViewModel", "Error loading favorites", e)
                _favorites.value = emptyList()
            }
        } ?: run {
            _favorites.value = emptyList()
        }
        
        _isLoading.value = false
    }

    fun addToFavorites(contact: Contact) {
        val currentFavorites = _favorites.value?.toMutableList() ?: mutableListOf()
        val normalizedPhone = normalizePhoneNumber(contact.phoneNumber)
        
        // Kiểm tra bằng normalized phone number
        if (!currentFavorites.any { normalizePhoneNumber(it.phoneNumber) == normalizedPhone }) {
            val favoriteContact = contact.copy(isFavorite = true)
            currentFavorites.add(favoriteContact)
            _favorites.value = currentFavorites
            
            // Mark as favorite in SIM storage
            simContactsHelper?.markContactAsFavorite(contact.phoneNumber)
        }
    }

    fun removeFromFavorites(contact: Contact) {
        android.util.Log.d("FavoritesViewModel", "Removing from favorites: ${contact.displayName} - ${contact.phoneNumber}")
        
        val currentFavorites = _favorites.value?.toMutableList() ?: mutableListOf()
        val normalizedPhone = normalizePhoneNumber(contact.phoneNumber)
        
        // So sánh bằng normalized phone number để tránh lỗi format
        val removedCount = currentFavorites.removeAll { 
            normalizePhoneNumber(it.phoneNumber) == normalizedPhone
        }
        
        android.util.Log.d("FavoritesViewModel", "Removed $removedCount items from list. New size: ${currentFavorites.size}")
        
        // Unmark as favorite in SIM storage FIRST
        simContactsHelper?.unmarkContactAsFavorite(contact.phoneNumber)
        
        // Then update LiveData to trigger UI update
        _favorites.value = currentFavorites
    }

    fun isFavorite(phoneNumber: String): Boolean {
        val normalizedPhone = normalizePhoneNumber(phoneNumber)
        return _favorites.value?.any { normalizePhoneNumber(it.phoneNumber) == normalizedPhone } ?: false
    }
}
