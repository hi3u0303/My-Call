package com.example.mycall.data.sim

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import com.example.mycall.data.contact.Contact

class SIMContactsHelper(private val context: Context) {
    
    companion object {
        /**
         * Chuẩn hóa số điện thoại để so sánh
         * Loại bỏ khoảng trắng, dấu gạch ngang, dấu ngoặc
         */
        fun normalizePhoneNumber(phoneNumber: String): String {
            return phoneNumber.replace(Regex("[\\s\\-().]"), "")
        }
    }
    
    /**
     * Lấy tất cả contacts từ SIM card
     */
    fun getAllSIMContacts(): List<Contact> {
        // Sử dụng Map với normalized phone number làm key để deduplicate
        val contactsMap = mutableMapOf<String, Contact>()
        
        try {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.TYPE,
                    ContactsContract.CommonDataKinds.Phone.LABEL,
                    ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.STARRED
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
                    val photoUri = c.getString(c.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.PHOTO_URI))
                    val starred = c.getInt(c.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.STARRED))
                    
                    if (!displayName.isNullOrEmpty() && !phoneNumber.isNullOrEmpty()) {
                        // Chuẩn hóa số điện thoại để deduplicate
                        val normalizedPhone = normalizePhoneNumber(phoneNumber)
                        
                        // Kết hợp trạng thái favorite từ hệ thống Android và local storage
                        val isSystemFavorite = starred == 1
                        val isLocalFavorite = isContactFavorite(phoneNumber)
                        val isFavorite = isSystemFavorite || isLocalFavorite
                        
                        // Tạo key unique dựa trên tên + số điện thoại đã chuẩn hóa
                        val uniqueKey = "${displayName.lowercase()}_${normalizedPhone}"
                        
                        // Chỉ thêm nếu chưa có trong map
                        if (!contactsMap.containsKey(uniqueKey)) {
                            val contact = Contact(
                                id = 0, // SIM contacts don't have database ID
                                displayName = displayName,
                                phoneNumber = phoneNumber, // Giữ nguyên format gốc để hiển thị
                                simId = getSIMIdFromPhoneType(phoneType),
                                simName = getSIMNameFromPhoneType(phoneType, phoneLabel),
                                photoUri = photoUri,
                                isFavorite = isFavorite,
                                isEmergency = false,
                                isBlocked = false
                            )
                            contactsMap[uniqueKey] = contact
                        }
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("SIMContactsHelper", "Error loading SIM contacts", e)
        }
        
        return contactsMap.values.toList()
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
        val normalized = normalizePhoneNumber(phoneNumber)
        val prefs = context.getSharedPreferences("favorites", Context.MODE_PRIVATE)
        val result = prefs.getBoolean("favorite_$normalized", false)
        android.util.Log.d("SIMContactsHelper", "Check favorite for $phoneNumber (normalized: $normalized): $result")
        return result
    }
    
    /**
     * Đánh dấu contact là favorite
     */
    fun markContactAsFavorite(phoneNumber: String) {
        val normalized = normalizePhoneNumber(phoneNumber)
        val prefs = context.getSharedPreferences("favorites", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("favorite_$normalized", true).commit()
        android.util.Log.d("SIMContactsHelper", "Marked favorite: $phoneNumber (normalized: $normalized)")
        
        // Cập nhật vào Android Contacts Database
        updateSystemContactStarred(phoneNumber, true)
    }
    
    /**
     * Bỏ đánh dấu contact là favorite
     */
    fun unmarkContactAsFavorite(phoneNumber: String) {
        val normalized = normalizePhoneNumber(phoneNumber)
        val prefs = context.getSharedPreferences("favorites", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("favorite_$normalized", false).commit() // Use commit() for synchronous write
        android.util.Log.d("SIMContactsHelper", "Unmarked favorite: $phoneNumber (normalized: $normalized)")
        
        // Cập nhật vào Android Contacts Database
        updateSystemContactStarred(phoneNumber, false)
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
     * Trả về danh sách contacts được đánh dấu favorite từ cả hệ thống và local storage
     */
    fun syncFavoritesWithSIM(): List<Contact> {
        val simContacts = getAllSIMContacts()
        // isFavorite đã được set đúng trong getAllSIMContacts() bằng cách kết hợp
        // cả starred từ hệ thống và SharedPreferences
        return simContacts.filter { it.isFavorite }
    }
    
    /**
     * Cập nhật trạng thái STARRED trong Android Contacts Database
     * Điều này đảm bảo favorite được đồng bộ với ứng dụng Contacts mặc định của hệ thống
     * 
     * @param phoneNumber Số điện thoại của contact cần cập nhật
     * @param starred True để đánh dấu là favorite, False để bỏ đánh dấu
     * @return True nếu cập nhật thành công, False nếu thất bại
     */
    private fun updateSystemContactStarred(phoneNumber: String, starred: Boolean): Boolean {
        try {
            // Bước 1: Tìm contact ID từ phone number
            val normalizedPhone = phoneNumber.replace(Regex("[\\s\\-().]"), "")
            val lookupUri = ContactsContract.PhoneLookup.CONTENT_FILTER_URI
            val phoneUri = Uri.withAppendedPath(lookupUri, Uri.encode(normalizedPhone))
            
            var contactId: Long? = null
            context.contentResolver.query(
                phoneUri,
                arrayOf(ContactsContract.PhoneLookup._ID),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    contactId = cursor.getLong(0)
                }
            }
            
            if (contactId == null) {
                android.util.Log.w("SIMContactsHelper", "⚠ Contact not found in system for phone: $phoneNumber")
                return false
            }
            
            // Bước 2: Cập nhật STARRED field trong Android Contacts Database
            val values = ContentValues()
            values.put(ContactsContract.Contacts.STARRED, if (starred) 1 else 0)
            
            val contactUri = ContentUris.withAppendedId(
                ContactsContract.Contacts.CONTENT_URI, 
                contactId!!
            )
            
            val rowsUpdated = context.contentResolver.update(contactUri, values, null, null)
            
            if (rowsUpdated > 0) {
                android.util.Log.d("SIMContactsHelper", "✓ Successfully updated STARRED=$starred for contact $contactId (phone: $phoneNumber)")
            } else {
                android.util.Log.w("SIMContactsHelper", "⚠ No rows updated for contact $contactId")
            }
            
            return rowsUpdated > 0
            
        } catch (e: SecurityException) {
            android.util.Log.e("SIMContactsHelper", "❌ Permission denied: Cannot update system contacts. WRITE_CONTACTS permission required.", e)
            return false
        } catch (e: Exception) {
            android.util.Log.e("SIMContactsHelper", "❌ Error updating system contact starred status", e)
            return false
        }
    }
}
