package com.example.mycall.utils

import android.content.Context
import android.util.Log
import com.example.mycall.data.sim.SIMContactsHelper

/**
 * Utility class để test tính năng đồng bộ favorites
 */
object FavoritesSyncTest {
    
    /**
     * Test đồng bộ favorites với SIM
     */
    fun testFavoritesSync(context: Context) {
        val simContactsHelper = SIMContactsHelper(context)
        
        Log.d("FavoritesSyncTest", "=== Testing Favorites Sync ===")
        
        // Test 1: Mark contact as favorite
        val testPhoneNumber = "0123456789"
        simContactsHelper.markContactAsFavorite(testPhoneNumber)
        val isFavorite1 = simContactsHelper.isContactFavorite(testPhoneNumber)
        Log.d("FavoritesSyncTest", "Mark as favorite: $isFavorite1 (should be true)")
        
        // Test 2: Unmark contact as favorite
        simContactsHelper.unmarkContactAsFavorite(testPhoneNumber)
        val isFavorite2 = simContactsHelper.isContactFavorite(testPhoneNumber)
        Log.d("FavoritesSyncTest", "Unmark as favorite: $isFavorite2 (should be false)")
        
        // Test 3: Get all SIM contacts
        val allContacts = simContactsHelper.getAllSIMContacts()
        Log.d("FavoritesSyncTest", "Total SIM contacts: ${allContacts.size}")
        
        // Test 4: Get favorite contacts
        val favoriteContacts = simContactsHelper.getFavoriteSIMContacts()
        Log.d("FavoritesSyncTest", "Favorite contacts: ${favoriteContacts.size}")
        
        // Test 5: Sync favorites
        val syncedFavorites = simContactsHelper.syncFavoritesWithSIM()
        Log.d("FavoritesSyncTest", "Synced favorites: ${syncedFavorites.size}")
        
        Log.d("FavoritesSyncTest", "=== Test Complete ===")
    }
    
    /**
     * Test với số điện thoại thực tế
     */
    fun testWithRealPhoneNumber(context: Context, phoneNumber: String) {
        val simContactsHelper = SIMContactsHelper(context)
        
        Log.d("FavoritesSyncTest", "=== Testing with real phone: $phoneNumber ===")
        
        // Mark as favorite
        simContactsHelper.markContactAsFavorite(phoneNumber)
        val isFavorite = simContactsHelper.isContactFavorite(phoneNumber)
        Log.d("FavoritesSyncTest", "Phone $phoneNumber is favorite: $isFavorite")
        
        // Unmark as favorite
        simContactsHelper.unmarkContactAsFavorite(phoneNumber)
        val isNotFavorite = simContactsHelper.isContactFavorite(phoneNumber)
        Log.d("FavoritesSyncTest", "Phone $phoneNumber is not favorite: $isNotFavorite")
    }
}
