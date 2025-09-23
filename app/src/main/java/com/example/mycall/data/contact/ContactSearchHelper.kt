package com.example.mycall.data.contact

import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.provider.ContactsContract
import android.util.Log
import androidx.core.content.ContextCompat

class ContactSearchHelper(private val context: Context) {
    
    private val contentResolver: ContentResolver = context.contentResolver
    
    /**
     * Kiểm tra quyền READ_CONTACTS
     */
    private fun hasContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Tìm kiếm liên lạc theo số điện thoại
     */
    fun searchContactsByPhoneNumber(phoneNumber: String): List<ContactSearchResult> {
        if (phoneNumber.isEmpty() || !hasContactsPermission()) return emptyList()
        
        val results = mutableListOf<ContactSearchResult>()
        
        try {
            val cursor: Cursor? = contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.PHOTO_URI
                ),
                "${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?",
                arrayOf("%$phoneNumber%"),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )
            
            cursor?.use { c ->
                val idIndex = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIndex = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIndex = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val photoIndex = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
                
                while (c.moveToNext()) {
                    val id = c.getLong(idIndex)
                    val name = c.getString(nameIndex) ?: "Unknown"
                    val number = c.getString(numberIndex) ?: ""
                    val photoUri = c.getString(photoIndex)
                    
                    // Tạo display name từ số điện thoại nếu không có tên
                    val displayName = if (name == "Unknown" || name.isEmpty()) {
                        "Liên lạc $number"
                    } else {
                        name
                    }
                    
                    results.add(
                        ContactSearchResult(
                            id = id,
                            name = name,
                            phoneNumber = number,
                            displayName = displayName,
                            photoUri = photoUri
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("ContactSearchHelper", "Error searching contacts", e)
        }
        
        Log.d("ContactSearchHelper", "Found ${results.size} contacts for phone number: $phoneNumber")
        return results
    }
    
    /**
     * Tìm kiếm liên lạc theo tên
     */
    fun searchContactsByName(query: String): List<ContactSearchResult> {
        if (query.isEmpty() || !hasContactsPermission()) return emptyList()
        
        val results = mutableListOf<ContactSearchResult>()
        
        try {
            val cursor: Cursor? = contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.PHOTO_URI
                ),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$query%"),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )
            
            cursor?.use { c ->
                val idIndex = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIndex = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIndex = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val photoIndex = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
                
                while (c.moveToNext()) {
                    val id = c.getLong(idIndex)
                    val name = c.getString(nameIndex) ?: "Unknown"
                    val number = c.getString(numberIndex) ?: ""
                    val photoUri = c.getString(photoIndex)
                    
                    results.add(
                        ContactSearchResult(
                            id = id,
                            name = name,
                            phoneNumber = number,
                            displayName = name,
                            photoUri = photoUri
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("ContactSearchHelper", "Error searching contacts by name", e)
        }
        
        Log.d("ContactSearchHelper", "Found ${results.size} contacts for name: $query")
        return results
    }
    
    /**
     * Tìm kiếm tổng hợp theo cả số điện thoại và tên
     */
    fun searchContacts(query: String): List<ContactSearchResult> {
        val phoneResults = searchContactsByPhoneNumber(query)
        val nameResults = searchContactsByName(query)
        
        // Kết hợp kết quả và loại bỏ trùng lặp
        val allResults = (phoneResults + nameResults).distinctBy { it.id }
        
        return allResults.sortedBy { it.displayName }
    }
}
