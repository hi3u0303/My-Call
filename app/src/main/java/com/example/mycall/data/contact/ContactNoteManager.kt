package com.example.mycall.data.contact

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.provider.ContactsContract
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * ContactNoteManager để quản lý việc lưu và lấy notes từ Contacts database của Android
 * Hỗ trợ đồng bộ với Google Account nếu contact được gắn với Google Account
 */
class ContactNoteManager(private val context: Context) {
    
    companion object {
        private const val TAG = "ContactNoteManager"
    }
    
    /**
     * Lưu note cho contact vào Contacts database
     * @param contactId ID của contact trong Contacts database
     * @param note Nội dung note cần lưu
     * @return true nếu lưu thành công, false nếu thất bại
     */
    suspend fun saveContactNote(contactId: Long, note: String): Boolean = withContext(Dispatchers.IO) {
        try {
            // Kiểm tra xem contact có tồn tại không
            if (!contactExists(contactId)) {
                Log.e(TAG, "Contact with ID $contactId does not exist")
                return@withContext false
            }
            
            // Kiểm tra xem note đã tồn tại chưa
            val existingNoteId = getExistingNoteId(contactId)
            
            if (existingNoteId != null) {
                // Cập nhật note hiện có
                updateExistingNote(existingNoteId, note)
            } else {
                // Tạo note mới
                createNewNote(contactId, note)
            }
            
            Log.d(TAG, "Successfully saved note for contact ID: $contactId")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error saving contact note", e)
            false
        }
    }
    
    /**
     * Lấy note của contact từ Contacts database
     * @param contactId ID của contact
     * @return note string hoặc null nếu không tìm thấy
     */
    suspend fun getContactNote(contactId: Long): String? = withContext(Dispatchers.IO) {
        try {
            val projection = arrayOf(
                ContactsContract.Data._ID,
                ContactsContract.Data.DATA1 // Note content
            )
            
            val selection = "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?"
            val selectionArgs = arrayOf(
                contactId.toString(),
                ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE
            )
            
            val cursor: Cursor? = context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                null
            )
            
            cursor?.use {
                if (it.moveToFirst()) {
                    val noteIndex = it.getColumnIndex(ContactsContract.Data.DATA1)
                    if (noteIndex >= 0) {
                        return@withContext it.getString(noteIndex)
                    }
                }
            }
            
            null
        } catch (e: Exception) {
            Log.e(TAG, "Error getting contact note", e)
            null
        }
    }
    
    /**
     * Xóa note của contact
     * @param contactId ID của contact
     * @return true nếu xóa thành công, false nếu thất bại
     */
    suspend fun deleteContactNote(contactId: Long): Boolean = withContext(Dispatchers.IO) {
        try {
            val selection = "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?"
            val selectionArgs = arrayOf(
                contactId.toString(),
                ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE
            )
            
            val deletedRows = context.contentResolver.delete(
                ContactsContract.Data.CONTENT_URI,
                selection,
                selectionArgs
            )
            
            Log.d(TAG, "Deleted $deletedRows note rows for contact ID: $contactId")
            deletedRows > 0
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting contact note", e)
            false
        }
    }
    
    /**
     * Lưu note cho contact bằng phone number (tìm contact ID trước)
     * @param phoneNumber Số điện thoại của contact
     * @param note Nội dung note
     * @return true nếu lưu thành công, false nếu thất bại
     */
    suspend fun saveContactNoteByPhone(phoneNumber: String, note: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val contactId = getContactIdByPhoneInternal(phoneNumber)
            if (contactId != null) {
                saveContactNote(contactId, note)
            } else {
                Log.e(TAG, "Contact not found for phone number: $phoneNumber")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error saving note by phone number", e)
            false
        }
    }
    
    /**
     * Lấy note của contact bằng phone number
     * @param phoneNumber Số điện thoại của contact
     * @return note string hoặc null nếu không tìm thấy
     */
    suspend fun getContactNoteByPhone(phoneNumber: String): String? = withContext(Dispatchers.IO) {
        try {
            val contactId = getContactIdByPhoneInternal(phoneNumber)
            if (contactId != null) {
                getContactNote(contactId)
            } else {
                Log.e(TAG, "Contact not found for phone number: $phoneNumber")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting note by phone number", e)
            null
        }
    }
    
    /**
     * Kiểm tra xem contact có tồn tại không
     */
    private fun contactExists(contactId: Long): Boolean {
        val projection = arrayOf(ContactsContract.Contacts._ID)
        val selection = "${ContactsContract.Contacts._ID} = ?"
        val selectionArgs = arrayOf(contactId.toString())
        
        val cursor: Cursor? = context.contentResolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            null
        )
        
        return cursor?.use { it.count > 0 } ?: false
    }
    
    /**
     * Lấy ID của note hiện có (nếu có)
     */
    private fun getExistingNoteId(contactId: Long): Long? {
        val projection = arrayOf(ContactsContract.Data._ID)
        val selection = "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?"
        val selectionArgs = arrayOf(
            contactId.toString(),
            ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE
        )
        
        val cursor: Cursor? = context.contentResolver.query(
            ContactsContract.Data.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            null
        )
        
        cursor?.use {
            if (it.moveToFirst()) {
                val idIndex = it.getColumnIndex(ContactsContract.Data._ID)
                if (idIndex >= 0) {
                    return it.getLong(idIndex)
                }
            }
        }
        
        return null
    }
    
    /**
     * Cập nhật note hiện có
     */
    private fun updateExistingNote(noteId: Long, note: String) {
        val values = ContentValues().apply {
            put(ContactsContract.Data.DATA1, note)
        }
        
        val selection = "${ContactsContract.Data._ID} = ?"
        val selectionArgs = arrayOf(noteId.toString())
        
        context.contentResolver.update(
            ContactsContract.Data.CONTENT_URI,
            values,
            selection,
            selectionArgs
        )
    }
    
    /**
     * Tạo note mới
     */
    private fun createNewNote(contactId: Long, note: String) {
        val values = ContentValues().apply {
            put(ContactsContract.Data.CONTACT_ID, contactId)
            put(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE)
            put(ContactsContract.Data.DATA1, note)
        }
        
        context.contentResolver.insert(ContactsContract.Data.CONTENT_URI, values)
    }
    
    
    /**
     * Kiểm tra xem contact có được đồng bộ với Google Account không
     * @param contactId ID của contact
     * @return true nếu contact được đồng bộ với Google, false nếu không
     */
    suspend fun isContactSyncedWithGoogle(contactId: Long): Boolean = withContext(Dispatchers.IO) {
        try {
            val projection = arrayOf(ContactsContract.RawContacts.ACCOUNT_TYPE)
            val selection = "${ContactsContract.RawContacts.CONTACT_ID} = ?"
            val selectionArgs = arrayOf(contactId.toString())
            
            val cursor: Cursor? = context.contentResolver.query(
                ContactsContract.RawContacts.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                null
            )
            
            cursor?.use {
                while (it.moveToNext()) {
                    val accountTypeIndex = it.getColumnIndex(ContactsContract.RawContacts.ACCOUNT_TYPE)
                    if (accountTypeIndex >= 0) {
                        val accountType = it.getString(accountTypeIndex)
                        if (accountType == "com.google") {
                            return@withContext true
                        }
                    }
                }
            }
            
            false
        } catch (e: Exception) {
            Log.e(TAG, "Error checking Google sync status", e)
            false
        }
    }
    
    /**
     * Lấy thông tin account của contact (để kiểm tra sync status)
     * @param contactId ID của contact
     * @return danh sách account types của contact
     */
    suspend fun getContactAccountTypes(contactId: Long): List<String> = withContext(Dispatchers.IO) {
        try {
            val accountTypes = mutableListOf<String>()
            val projection = arrayOf(ContactsContract.RawContacts.ACCOUNT_TYPE)
            val selection = "${ContactsContract.RawContacts.CONTACT_ID} = ?"
            val selectionArgs = arrayOf(contactId.toString())
            
            val cursor: Cursor? = context.contentResolver.query(
                ContactsContract.RawContacts.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                null
            )
            
            cursor?.use {
                while (it.moveToNext()) {
                    val accountTypeIndex = it.getColumnIndex(ContactsContract.RawContacts.ACCOUNT_TYPE)
                    if (accountTypeIndex >= 0) {
                        val accountType = it.getString(accountTypeIndex)
                        if (accountType != null) {
                            accountTypes.add(accountType)
                        }
                    }
                }
            }
            
            accountTypes
        } catch (e: Exception) {
            Log.e(TAG, "Error getting contact account types", e)
            emptyList()
        }
    }
    
    /**
     * Xóa note của contact bằng phone number
     * @param phoneNumber Số điện thoại của contact
     * @return true nếu xóa thành công, false nếu thất bại
     */
    suspend fun deleteContactNoteByPhone(phoneNumber: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val contactId = getContactIdByPhoneInternal(phoneNumber)
            if (contactId != null) {
                deleteContactNote(contactId)
            } else {
                Log.e(TAG, "Contact not found for phone number: $phoneNumber")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting note by phone number", e)
            false
        }
    }
    
    /**
     * Lấy contact ID bằng phone number (public method for testing)
     */
    suspend fun getContactIdByPhone(phoneNumber: String): Long? = withContext(Dispatchers.IO) {
        getContactIdByPhoneInternal(phoneNumber)
    }
    
    /**
     * Internal method to get contact ID by phone number
     */
    private fun getContactIdByPhoneInternal(phoneNumber: String): Long? {
        val projection = arrayOf(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
        val selection = "${ContactsContract.CommonDataKinds.Phone.NUMBER} = ?"
        val selectionArgs = arrayOf(phoneNumber)
        
        val cursor: Cursor? = context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            null
        )
        
        cursor?.use {
            if (it.moveToFirst()) {
                val contactIdIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                if (contactIdIndex >= 0) {
                    return it.getLong(contactIdIndex)
                }
            }
        }
        
        return null
    }
}
