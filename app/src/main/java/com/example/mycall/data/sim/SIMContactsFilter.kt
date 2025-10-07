package com.example.mycall.data.sim

import android.content.Context
import android.database.Cursor
import android.provider.ContactsContract
import android.util.Log
import com.example.mycall.data.contact.Contact
import com.example.mycall.utils.PermissionHelper

/**
 * Helper class để lọc và truy cập SIM contacts với URI và filter phù hợp
 */
class SIMContactsFilter(private val context: Context) {
    
    private val permissionHelper = PermissionHelper(context)
    
    companion object {
        private const val TAG = "SIMContactsFilter"
        
        // URI khác nhau để truy cập SIM contacts
        const val SIM_CONTACTS_URI = "content://com.android.contacts/sim"
        const val SIM_RAW_CONTACTS_URI = "content://com.android.contacts/raw_contacts"
    }
    
    /**
     * Lấy tất cả SIM contacts với filter phù hợp
     */
    fun getAllSIMContacts(removeDuplicates: Boolean = false): List<Contact> {
        val contacts = mutableListOf<Contact>()
        
        if (!permissionHelper.hasAllSIMContactsPermissions()) {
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
                ContactsContract.RawContacts.ACCOUNT_TYPE,
                ContactsContract.RawContacts.SYNC1
            )
            
            // Filter để lọc chỉ SIM contacts
            val selection = "${ContactsContract.RawContacts.ACCOUNT_TYPE} = ?"
            val selectionArgs = arrayOf("com.android.sim")
            
            val cursor = context.contentResolver.query(
                uri,
                projection,
                selection,
                selectionArgs,
                "${ContactsContract.RawContacts.DISPLAY_NAME_PRIMARY} ASC"
            )
            
            cursor?.use { c ->
                val idIndex = c.getColumnIndex(ContactsContract.RawContacts._ID)
                val nameIndex = c.getColumnIndex(ContactsContract.RawContacts.DISPLAY_NAME_PRIMARY)
                val accountNameIndex = c.getColumnIndex(ContactsContract.RawContacts.ACCOUNT_NAME)
                val accountTypeIndex = c.getColumnIndex(ContactsContract.RawContacts.ACCOUNT_TYPE)
                val sync1Index = c.getColumnIndex(ContactsContract.RawContacts.SYNC1)
                
                while (c.moveToNext()) {
                    try {
                        val rawContactId = c.getLong(idIndex)
                        val displayName = c.getString(nameIndex) ?: "Unknown"
                        val accountName = c.getString(accountNameIndex)
                        val accountType = c.getString(accountTypeIndex)
                        val sync1 = c.getString(sync1Index)
                        
                        // Lấy số điện thoại từ Data table
                        val phoneNumbers = getPhoneNumbersForContact(rawContactId)
                        
                        for (phoneNumber in phoneNumbers) {
                            if (phoneNumber.isNotEmpty()) {
                                val simId = extractSIMIdFromAccount(accountName, sync1)
                                val simName = extractSIMNameFromAccount(accountName)
                                
                                val contact = Contact(
                                    id = rawContactId,
                                    displayName = displayName,
                                    phoneNumber = phoneNumber,
                                    simId = simId,
                                    simName = simName,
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
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error getting SIM contacts", e)
        }
        
        return if (removeDuplicates) {
            contacts.distinctBy { it.phoneNumber }
        } else {
            contacts // Không loại bỏ trùng lặp để hiển thị tất cả contacts
        }
    }
    
    /**
     * Lấy SIM contacts theo SIM ID cụ thể
     */
    fun getSIMContactsBySIMId(simId: Int, removeDuplicates: Boolean = false): List<Contact> {
        val contacts = mutableListOf<Contact>()
        
        if (!permissionHelper.hasAllSIMContactsPermissions()) {
            Log.e(TAG, "Missing required permissions for SIM contacts")
            return contacts
        }
        
        try {
            val uri = ContactsContract.RawContacts.CONTENT_URI
            val projection = arrayOf(
                ContactsContract.RawContacts._ID,
                ContactsContract.RawContacts.DISPLAY_NAME_PRIMARY,
                ContactsContract.RawContacts.ACCOUNT_NAME,
                ContactsContract.RawContacts.ACCOUNT_TYPE,
                ContactsContract.RawContacts.SYNC1
            )
            
            // Filter để lọc SIM contacts theo SIM ID
            val selection = "${ContactsContract.RawContacts.ACCOUNT_TYPE} = ? AND ${ContactsContract.RawContacts.ACCOUNT_NAME} LIKE ?"
            val selectionArgs = arrayOf("com.android.sim", "SIM_$simId%")
            
            val cursor = context.contentResolver.query(
                uri,
                projection,
                selection,
                selectionArgs,
                "${ContactsContract.RawContacts.DISPLAY_NAME_PRIMARY} ASC"
            )
            
            cursor?.use { c ->
                val idIndex = c.getColumnIndex(ContactsContract.RawContacts._ID)
                val nameIndex = c.getColumnIndex(ContactsContract.RawContacts.DISPLAY_NAME_PRIMARY)
                val accountNameIndex = c.getColumnIndex(ContactsContract.RawContacts.ACCOUNT_NAME)
                
                while (c.moveToNext()) {
                    try {
                        val rawContactId = c.getLong(idIndex)
                        val displayName = c.getString(nameIndex) ?: "Unknown"
                        val accountName = c.getString(accountNameIndex)
                        
                        val phoneNumbers = getPhoneNumbersForContact(rawContactId)
                        
                        for (phoneNumber in phoneNumbers) {
                            if (phoneNumber.isNotEmpty()) {
                                val contact = Contact(
                                    id = rawContactId,
                                    displayName = displayName,
                                    phoneNumber = phoneNumber,
                                    simId = simId,
                                    simName = accountName ?: "SIM $simId",
                                    isFavorite = false,
                                    isEmergency = false,
                                    isBlocked = false
                                )
                                contacts.add(contact)
                            }
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error processing SIM contact for SIM $simId", e)
                    }
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error getting SIM contacts for SIM $simId", e)
        }
        
        return if (removeDuplicates) {
            contacts.distinctBy { it.phoneNumber }
        } else {
            contacts // Không loại bỏ trùng lặp để hiển thị tất cả contacts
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
     * Trích xuất SIM ID từ account name hoặc sync1
     */
    private fun extractSIMIdFromAccount(accountName: String?, sync1: String?): Int {
        return try {
            // Thử lấy từ sync1 trước
            sync1?.toIntOrNull() ?: run {
                // Nếu không có, thử trích xuất từ account name
                accountName?.let { name ->
                    val match = Regex("SIM_(\\d+)").find(name)
                    match?.groupValues?.get(1)?.toIntOrNull() ?: 0
                } ?: 0
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error extracting SIM ID", e)
            0
        }
    }
    
    /**
     * Trích xuất SIM name từ account name
     */
    private fun extractSIMNameFromAccount(accountName: String?): String {
        return accountName ?: "Unknown SIM"
    }
    
    /**
     * Lấy thống kê SIM contacts
     */
    fun getSIMContactsStatistics(): SIMContactsStatistics {
        val allContacts = getAllSIMContacts()
        val contactsBySIM = allContacts.groupBy { it.simId }
        
        return SIMContactsStatistics(
            totalContacts = allContacts.size,
            contactsBySIM = contactsBySIM.mapValues { it.value.size },
            availableSIMs = contactsBySIM.keys.toList()
        )
    }
    
    /**
     * Data class cho thống kê SIM contacts
     */
    data class SIMContactsStatistics(
        val totalContacts: Int,
        val contactsBySIM: Map<Int, Int>,
        val availableSIMs: List<Int>
    )
}
