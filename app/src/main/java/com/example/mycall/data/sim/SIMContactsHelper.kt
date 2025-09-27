package com.example.mycall.data.sim

import android.content.Context
import android.provider.ContactsContract
import com.example.mycall.data.contact.Contact

class SIMContactsHelper(private val context: Context) {
    
    /**
     * Lấy tất cả contacts từ SIM card
     */
    fun getAllSIMContacts(): List<Contact> {
        val contacts = mutableListOf<Contact>()
        
        try {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.TYPE,
                    ContactsContract.CommonDataKinds.Phone.LABEL
                ),
                null,
                null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
            )
            
            cursor?.use { c ->
                while (c.moveToNext()) {
                    val displayName = c.getString(c.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME))
                    val phoneNumber = c.getString(c.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER))
                    val phoneType = c.getInt(c.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.TYPE))
                    val phoneLabel = c.getString(c.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.LABEL))
                    
                    if (!displayName.isNullOrEmpty() && !phoneNumber.isNullOrEmpty()) {
                        val contact = Contact(
                            id = 0, // SIM contacts don't have database ID
                            displayName = displayName,
                            phoneNumber = phoneNumber,
                            simId = getSIMIdFromPhoneType(phoneType),
                            simName = getSIMNameFromPhoneType(phoneType, phoneLabel),
                            isFavorite = false, // Will be updated from favorites list
                            isEmergency = false,
                            isBlocked = false
                        )
                        contacts.add(contact)
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("SIMContactsHelper", "Error loading SIM contacts", e)
        }
        
        return contacts
    }
    
    /**
     * Lấy contacts yêu thích từ SIM
     */
    fun getFavoriteSIMContacts(): List<Contact> {
        val allContacts = getAllSIMContacts()
        // TODO: Implement logic to check which contacts are marked as favorites
        // This could be stored in SharedPreferences or a local database
        return allContacts.filter { contact ->
            isContactFavorite(contact.phoneNumber)
        }
    }
    
    /**
     * Kiểm tra xem contact có phải là favorite không
     */
    fun isContactFavorite(phoneNumber: String): Boolean {
        val prefs = context.getSharedPreferences("favorites", Context.MODE_PRIVATE)
        return prefs.getBoolean("favorite_$phoneNumber", false)
    }
    
    /**
     * Đánh dấu contact là favorite
     */
    fun markContactAsFavorite(phoneNumber: String) {
        val prefs = context.getSharedPreferences("favorites", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("favorite_$phoneNumber", true).apply()
    }
    
    /**
     * Bỏ đánh dấu contact là favorite
     */
    fun unmarkContactAsFavorite(phoneNumber: String) {
        val prefs = context.getSharedPreferences("favorites", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("favorite_$phoneNumber", false).apply()
    }
    
    /**
     * Lấy SIM ID từ phone type
     */
    private fun getSIMIdFromPhoneType(phoneType: Int): Int {
        return when (phoneType) {
            ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE -> 0
            ContactsContract.CommonDataKinds.Phone.TYPE_WORK_MOBILE -> 1
            else -> 0
        }
    }
    
    /**
     * Lấy SIM name từ phone type và label
     */
    private fun getSIMNameFromPhoneType(phoneType: Int, phoneLabel: String?): String {
        return when (phoneType) {
            ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE -> "SIM 1"
            ContactsContract.CommonDataKinds.Phone.TYPE_WORK_MOBILE -> "SIM 2"
            else -> phoneLabel ?: "Unknown"
        }
    }
    
    /**
     * Đồng bộ favorites với SIM contacts
     */
    fun syncFavoritesWithSIM(): List<Contact> {
        val simContacts = getAllSIMContacts()
        val favoriteContacts = mutableListOf<Contact>()
        
        for (contact in simContacts) {
            if (isContactFavorite(contact.phoneNumber)) {
                favoriteContacts.add(contact.copy(isFavorite = true))
            }
        }
        
        return favoriteContacts
    }
}
