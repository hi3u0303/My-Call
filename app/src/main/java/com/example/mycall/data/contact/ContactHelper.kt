package com.example.mycall.data.contact

import android.content.Context
import android.database.Cursor
import android.provider.ContactsContract
import android.util.Log
import com.example.mycall.data.sim.SIMHelper
import com.example.mycall.data.sim.SIMAccount
import com.example.mycall.data.sim.SIMContactsImporter
import com.example.mycall.data.sim.SIMContactsFilter
import android.content.pm.PackageManager
import android.Manifest

/**
 * ContactHelper để lấy danh sách liên lạc từ SIM và hệ thống
 */
class ContactHelper(private val context: Context) {
    
    private val simHelper = SIMHelper(context)
    private val simContactsImporter = SIMContactsImporter(context)
    private val simContactsFilter = SIMContactsFilter(context)
    
    companion object {
        private const val TAG = "ContactHelper"
    }
    
    /**
     * Lấy tất cả liên lạc từ SIM cụ thể sử dụng URI và filter phù hợp
     */
    fun getContactsFromSIM(simId: Int): List<Contact> {
        val contacts = mutableListOf<Contact>()
        
        // Kiểm tra quyền trước khi truy cập
        if (!hasRequiredPermissions()) {
            Log.e(TAG, "Missing required permissions for SIM contacts")
            return contacts
        }
        
        try {
            // Sử dụng URI khác để truy cập SIM contacts
            val uri = ContactsContract.RawContacts.CONTENT_URI
            val projection = arrayOf(
                ContactsContract.RawContacts._ID,
                ContactsContract.RawContacts.DISPLAY_NAME_PRIMARY,
                ContactsContract.RawContacts.ACCOUNT_NAME,
                ContactsContract.RawContacts.ACCOUNT_TYPE
            )
            
            // Filter để lọc SIM contacts
            val selection = "${ContactsContract.RawContacts.ACCOUNT_TYPE} = ? AND ${ContactsContract.RawContacts.ACCOUNT_NAME} LIKE ?"
            val selectionArgs = arrayOf("com.android.sim", "SIM_$simId%")
            
            val cursor: Cursor? = try {
                context.contentResolver.query(
                    uri,
                    projection,
                    selection,
                    selectionArgs,
                    "${ContactsContract.RawContacts.DISPLAY_NAME_PRIMARY} ASC"
                )
            } catch (e: SecurityException) {
                Log.e(TAG, "Permission denied for SIM contacts", e)
                null
            }
            
            // Cache SIM info
            val simName = simHelper.getAvailableSIMCards()
                .find { sim -> sim.subscriptionId == simId }?.displayName ?: "SIM $simId"
            
            cursor?.use { c ->
                val idIndex = c.getColumnIndex(ContactsContract.RawContacts._ID)
                val nameIndex = c.getColumnIndex(ContactsContract.RawContacts.DISPLAY_NAME_PRIMARY)
                val accountNameIndex = c.getColumnIndex(ContactsContract.RawContacts.ACCOUNT_NAME)
                
                if (idIndex >= 0 && nameIndex >= 0) {
                    while (c.moveToNext()) {
                        try {
                            val rawContactId = c.getLong(idIndex)
                            val displayName = c.getString(nameIndex) ?: "Không tên"
                            val accountName = c.getString(accountNameIndex)
                            
                            // Lấy số điện thoại từ Data table
                            val phoneNumbers = getPhoneNumbersForContact(rawContactId)
                            
                            for (phoneNumber in phoneNumbers) {
                                if (phoneNumber.isNotEmpty()) {
                                    val contact = Contact(
                                        id = rawContactId,
                                        displayName = displayName,
                                        phoneNumber = phoneNumber,
                                        simId = simId,
                                        simName = accountName ?: simName,
                                        isFavorite = false,
                                        isEmergency = false,
                                        isBlocked = false
                                    )
                                    contacts.add(contact)
                                }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Error processing SIM contact", e)
                        }
                    }
                } else {
                    Log.e(TAG, "Invalid column indices for SIM contacts")
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error getting SIM contacts for SIM $simId", e)
        }
        
        return contacts // Không loại bỏ trùng lặp để hiển thị tất cả contacts
    }
    
    /**
     * Lấy tất cả liên lạc một lần duy nhất (tối ưu hóa)
     * Cache SIM info để tránh gọi getAvailableSIMCards() nhiều lần
     */
    fun getAllContactsOptimized(): List<Contact> {
        val contacts = mutableListOf<Contact>()
        
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
            ContactsContract.CommonDataKinds.Email.ADDRESS
        )
        
        // Cache SIM info một lần duy nhất
        val availableSIMs = simHelper.getAvailableSIMCards()
        val defaultSim = availableSIMs.firstOrNull() ?: SIMAccount.getDefaultSIM()
        
        val cursor: Cursor? = try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission denied for contacts", e)
            null
        }
        
        cursor?.use {
            val idIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val photoIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
            
            if (idIndex >= 0 && nameIndex >= 0 && numberIndex >= 0 && photoIndex >= 0) {
                while (it.moveToNext()) {
                    try {
                        val id = it.getLong(idIndex)
                        val displayName = it.getString(nameIndex) ?: "No name"
                        val phoneNumber = it.getString(numberIndex) ?: ""
                        val photoUri = it.getString(photoIndex)
                        
                        if (phoneNumber.isNotEmpty()) {
                            val contact = Contact(
                                id = id,
                                displayName = displayName,
                                phoneNumber = phoneNumber,
                                simId = defaultSim.subscriptionId,
                                simName = defaultSim.displayName,
                                photoUri = photoUri
                            )
                            
                            contacts.add(contact)
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error processing contact", e)
                    }
                }
            }
        }
        
        return contacts // Không loại bỏ trùng lặp để hiển thị tất cả contacts
    }
    
    /**
     * Lấy tất cả liên lạc từ tất cả SIM
     */
    fun getAllContacts(): List<Contact> {
        val allContacts = mutableListOf<Contact>()
        val availableSIMs = simHelper.getAvailableSIMCards()
        
        availableSIMs.forEach { sim ->
            val simContacts = getContactsFromSIM(sim.subscriptionId)
            allContacts.addAll(simContacts)
        }
        
        return allContacts // Không loại bỏ trùng lặp để hiển thị tất cả contacts
    }
    
    /**
     * Lấy liên lạc theo tên
     */
    fun searchContacts(query: String): List<Contact> {
        val allContacts = getAllContacts()
        return allContacts.filter { contact ->
            contact.displayName.contains(query, ignoreCase = true) ||
            contact.phoneNumber.contains(query, ignoreCase = true)
        }
    }
    
    /**
     * Lấy liên lạc yêu thích
     */
    fun getFavoriteContacts(): List<Contact> {
        val allContacts = getAllContacts()
        return allContacts.filter { it.isFavorite }
    }
    
    /**
     * Lấy số lượng liên lạc theo SIM
     */
    fun getContactCountBySIM(simId: Int): Int {
        return getContactsFromSIM(simId).size
    }
    
    /**
     * Lấy thống kê liên lạc
     */
    fun getContactStatistics(): ContactStatistics {
        val allContacts = getAllContacts()
        val availableSIMs = simHelper.getAvailableSIMCards()
        
        val contactsBySIM = availableSIMs.map { sim ->
            sim.displayName to getContactCountBySIM(sim.subscriptionId)
        }.toMap()
        
        return ContactStatistics(
            totalContacts = allContacts.size,
            contactsBySIM = contactsBySIM,
            favoriteContacts = allContacts.count { it.isFavorite }
        )
    }
    
    /**
     * Lưu liên lạc vào SIM
     * Note: Android không hỗ trợ lưu trực tiếp vào SIM, sẽ lưu vào hệ thống contacts
     */
    fun saveContactToSIM(contact: Contact, simId: Int): Boolean {
        return try {
            val values = android.content.ContentValues().apply {
                put(ContactsContract.RawContacts.ACCOUNT_NAME, "SIM_$simId")
                put(ContactsContract.RawContacts.ACCOUNT_TYPE, "com.android.sim")
            }
            
            val rawContactUri = context.contentResolver.insert(
                ContactsContract.RawContacts.CONTENT_URI,
                values
            )
            
            if (rawContactUri != null) {
                val rawContactId = rawContactUri.lastPathSegment?.toLongOrNull()
                
                if (rawContactId != null) {
                    // Thêm tên
                    val nameValues = android.content.ContentValues().apply {
                        put(ContactsContract.Data.RAW_CONTACT_ID, rawContactId)
                        put(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                        put(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, contact.displayName)
                    }
                    context.contentResolver.insert(ContactsContract.Data.CONTENT_URI, nameValues)
                    
                    // Thêm số điện thoại
                    val phoneValues = android.content.ContentValues().apply {
                        put(ContactsContract.Data.RAW_CONTACT_ID, rawContactId)
                        put(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                        put(ContactsContract.CommonDataKinds.Phone.NUMBER, contact.phoneNumber)
                        put(ContactsContract.CommonDataKinds.Phone.TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                    }
                    context.contentResolver.insert(ContactsContract.Data.CONTENT_URI, phoneValues)
                    
                    // Thêm email nếu có
                    contact.email?.let { email ->
                        val emailValues = android.content.ContentValues().apply {
                            put(ContactsContract.Data.RAW_CONTACT_ID, rawContactId)
                            put(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                            put(ContactsContract.CommonDataKinds.Email.ADDRESS, email)
                            put(ContactsContract.CommonDataKinds.Email.TYPE, ContactsContract.CommonDataKinds.Email.TYPE_HOME)
                        }
                        context.contentResolver.insert(ContactsContract.Data.CONTENT_URI, emailValues)
                    }
                    
                    true
                } else {
                    false
                }
            } else {
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error saving contact to SIM", e)
            false
        }
    }
    
    /**
     * Lấy số điện thoại cho contact từ Data table
     */
    private fun getPhoneNumbersForContact(rawContactId: Long): List<String> {
        val phoneNumbers = mutableListOf<String>()
        
        try {
            val uri = ContactsContract.Data.CONTENT_URI
            val projection = arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val selection = "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?"
            val selectionArgs = arrayOf(rawContactId.toString(), ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
            
            val cursor = context.contentResolver.query(
                uri,
                projection,
                selection,
                selectionArgs,
                null
            )
            
            cursor?.use { c ->
                val numberIndex = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (c.moveToNext()) {
                    val phoneNumber = c.getString(numberIndex)
                    if (!phoneNumber.isNullOrEmpty()) {
                        phoneNumbers.add(phoneNumber)
                    }
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error getting phone numbers for contact $rawContactId", e)
        }
        
        return phoneNumbers
    }
    
    /**
     * Kiểm tra quyền cần thiết
     */
    private fun hasRequiredPermissions(): Boolean {
        val hasReadContacts = context.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        val hasReadPhoneState = context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
        
        return hasReadContacts && hasReadPhoneState
    }
    
    /**
     * Import danh bạ từ SIM vào hệ thống
     */
    fun importSIMContactsToSystem(): SIMContactsImporter.ImportResult {
        return simContactsImporter.importAllSIMContacts()
    }
    
    /**
     * Import danh bạ từ SIM cụ thể vào hệ thống
     */
    fun importSIMContactsToSystem(simId: Int): SIMContactsImporter.ImportResult {
        return simContactsImporter.importSIMContacts(simId)
    }
    
    /**
     * Lấy tất cả SIM contacts với filter phù hợp
     */
    fun getAllSIMContactsWithFilter(removeDuplicates: Boolean = false): List<Contact> {
        return simContactsFilter.getAllSIMContacts(removeDuplicates)
    }
    
    /**
     * Lấy SIM contacts theo SIM ID với filter
     */
    fun getSIMContactsBySIMIdWithFilter(simId: Int, removeDuplicates: Boolean = false): List<Contact> {
        return simContactsFilter.getSIMContactsBySIMId(simId, removeDuplicates)
    }
    
    /**
     * Lấy thống kê SIM contacts
     */
    fun getSIMContactsStatistics(): SIMContactsFilter.SIMContactsStatistics {
        return simContactsFilter.getSIMContactsStatistics()
    }
    
    /**
     * Lấy tất cả contacts với tùy chọn loại bỏ trùng lặp
     */
    fun getAllContactsWithDeduplication(removeDuplicates: Boolean = false): List<Contact> {
        val allContacts = getAllContacts()
        return if (removeDuplicates) {
            allContacts.distinctBy { it.phoneNumber }
        } else {
            allContacts
        }
    }
    
    /**
     * Lấy SIM contacts với tùy chọn loại bỏ trùng lặp
     */
    fun getSIMContactsWithDeduplication(simId: Int, removeDuplicates: Boolean = false): List<Contact> {
        val simContacts = getContactsFromSIM(simId)
        return if (removeDuplicates) {
            simContacts.distinctBy { it.phoneNumber }
        } else {
            simContacts
        }
    }
    
    /**
     * Lấy tất cả SIM contacts với filter và tùy chọn loại bỏ trùng lặp
     */
    fun getAllSIMContactsWithFilterAndDeduplication(removeDuplicates: Boolean = false): List<Contact> {
        val simContacts = getAllSIMContactsWithFilter()
        return if (removeDuplicates) {
            simContacts.distinctBy { it.phoneNumber }
        } else {
            simContacts
        }
    }
    
    /**
     * Xóa contact khỏi hệ thống Android
     * @param contactId ID của contact cần xóa
     * @return true nếu xóa thành công, false nếu thất bại
     */
    fun deleteContact(contactId: Long): Boolean {
        return try {
            // Xóa contact bằng cách xóa RawContact
            val uri = ContactsContract.RawContacts.CONTENT_URI
            val selection = "${ContactsContract.RawContacts.CONTACT_ID} = ?"
            val selectionArgs = arrayOf(contactId.toString())
            
            val deletedRows = context.contentResolver.delete(uri, selection, selectionArgs)
            
            if (deletedRows > 0) {
                Log.d(TAG, "Successfully deleted contact ID: $contactId ($deletedRows rows)")
                true
            } else {
                Log.w(TAG, "No rows deleted for contact ID: $contactId")
                false
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission denied for deleting contact", e)
            false
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting contact ID: $contactId", e)
            false
        }
    }
    
    /**
     * Xóa contact theo số điện thoại
     * @param phoneNumber Số điện thoại của contact cần xóa
     * @return true nếu xóa thành công, false nếu thất bại
     */
    fun deleteContactByPhoneNumber(phoneNumber: String): Boolean {
        return try {
            // Tìm contact ID từ số điện thoại
            val contactId = getContactIdByPhoneNumber(phoneNumber)
            
            if (contactId != null) {
                deleteContact(contactId)
            } else {
                Log.w(TAG, "Contact not found for phone number: $phoneNumber")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting contact by phone number: $phoneNumber", e)
            false
        }
    }
    
    /**
     * Lấy contact ID từ số điện thoại
     */
    private fun getContactIdByPhoneNumber(phoneNumber: String): Long? {
        return try {
            val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            val projection = arrayOf(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val selection = "${ContactsContract.CommonDataKinds.Phone.NUMBER} = ?"
            val selectionArgs = arrayOf(phoneNumber)
            
            val cursor = context.contentResolver.query(
                uri,
                projection,
                selection,
                selectionArgs,
                null
            )
            
            cursor?.use {
                if (it.moveToFirst()) {
                    val idIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                    if (idIndex >= 0) {
                        return it.getLong(idIndex)
                    }
                }
            }
            
            null
        } catch (e: Exception) {
            Log.e(TAG, "Error getting contact ID for phone number: $phoneNumber", e)
            null
        }
    }
    
    /**
     * Data class cho thống kê liên lạc
     */
    data class ContactStatistics(
        val totalContacts: Int,
        val contactsBySIM: Map<String, Int>,
        val favoriteContacts: Int
    )
}
