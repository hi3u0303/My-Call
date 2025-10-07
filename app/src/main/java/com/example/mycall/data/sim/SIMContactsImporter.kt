package com.example.mycall.data.sim

import android.content.Context
import android.content.ContentValues
import android.provider.ContactsContract
import android.telephony.SubscriptionManager
import android.util.Log
import com.example.mycall.data.contact.Contact

/**
 * Helper class để import danh bạ từ SIM vào hệ thống contacts
 */
class SIMContactsImporter(private val context: Context) {
    
    private val subscriptionManager = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as SubscriptionManager
    
    companion object {
        private const val TAG = "SIMContactsImporter"
    }
    
    /**
     * Import tất cả danh bạ từ SIM vào hệ thống
     */
    fun importAllSIMContacts(): ImportResult {
        val result = ImportResult()
        
        try {
            val availableSIMs = getAvailableSIMCards()
            
            for (sim in availableSIMs) {
                val simContacts = getSIMContacts(sim.subscriptionId)
                val importedCount = importContactsToSystem(simContacts, sim)
                result.addResult(sim.displayName, importedCount, simContacts.size)
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error importing SIM contacts", e)
            result.error = e.message
        }
        
        return result
    }
    
    /**
     * Import danh bạ từ SIM cụ thể
     */
    fun importSIMContacts(simId: Int): ImportResult {
        val result = ImportResult()
        
        try {
            val sim = getSIMById(simId)
            if (sim != null) {
                val simContacts = getSIMContacts(simId)
                val importedCount = importContactsToSystem(simContacts, sim)
                result.addResult(sim.displayName, importedCount, simContacts.size)
            } else {
                result.error = "SIM not found"
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error importing SIM contacts for SIM $simId", e)
            result.error = e.message
        }
        
        return result
    }
    
    /**
     * Lấy danh sách SIM có sẵn
     */
    private fun getAvailableSIMCards(): List<SIMAccount> {
        val simList = mutableListOf<SIMAccount>()
        
        try {
            val subscriptionInfoList = subscriptionManager.activeSubscriptionInfoList
            subscriptionInfoList?.forEach { info ->
                simList.add(SIMAccount.fromSubscriptionInfo(info))
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission denied for subscription info", e)
        }
        
        return simList
    }
    
    /**
     * Lấy SIM theo ID
     */
    private fun getSIMById(simId: Int): SIMAccount? {
        return getAvailableSIMCards().find { it.subscriptionId == simId }
    }
    
    /**
     * Lấy danh bạ từ SIM sử dụng URI và filter phù hợp
     */
    private fun getSIMContacts(simId: Int): List<Contact> {
        val contacts = mutableListOf<Contact>()
        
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
            
            val cursor = context.contentResolver.query(
                uri,
                projection,
                selection,
                selectionArgs,
                null
            )
            
            cursor?.use { c ->
                val idIndex = c.getColumnIndex(ContactsContract.RawContacts._ID)
                val nameIndex = c.getColumnIndex(ContactsContract.RawContacts.DISPLAY_NAME_PRIMARY)
                val accountNameIndex = c.getColumnIndex(ContactsContract.RawContacts.ACCOUNT_NAME)
                
                while (c.moveToNext()) {
                    val rawContactId = c.getLong(idIndex)
                    val displayName = c.getString(nameIndex) ?: "Unknown"
                    val accountName = c.getString(accountNameIndex)
                    
                    // Lấy số điện thoại từ Data table
                    val phoneNumbers = getPhoneNumbersForContact(rawContactId)
                    
                    for (phoneNumber in phoneNumbers) {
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
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error getting SIM contacts for SIM $simId", e)
        }
        
        return contacts
    }
    
    /**
     * Lấy số điện thoại cho contact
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
     * Import contacts vào hệ thống
     */
    private fun importContactsToSystem(contacts: List<Contact>, sim: SIMAccount): Int {
        var importedCount = 0
        
        for (contact in contacts) {
            if (importContactToSystem(contact, sim)) {
                importedCount++
            }
        }
        
        return importedCount
    }
    
    /**
     * Import một contact vào hệ thống
     */
    private fun importContactToSystem(contact: Contact, sim: SIMAccount): Boolean {
        return try {
            // Tạo RawContact với account SIM
            val rawContactValues = ContentValues().apply {
                put(ContactsContract.RawContacts.ACCOUNT_NAME, "SIM_${sim.subscriptionId}")
                put(ContactsContract.RawContacts.ACCOUNT_TYPE, "com.android.sim")
                put(ContactsContract.RawContacts.SYNC1, sim.subscriptionId.toString())
            }
            
            val rawContactUri = context.contentResolver.insert(
                ContactsContract.RawContacts.CONTENT_URI,
                rawContactValues
            )
            
            if (rawContactUri != null) {
                val rawContactId = rawContactUri.lastPathSegment?.toLongOrNull()
                
                if (rawContactId != null) {
                    // Thêm tên
                    val nameValues = ContentValues().apply {
                        put(ContactsContract.Data.RAW_CONTACT_ID, rawContactId)
                        put(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                        put(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, contact.displayName)
                    }
                    context.contentResolver.insert(ContactsContract.Data.CONTENT_URI, nameValues)
                    
                    // Thêm số điện thoại
                    val phoneValues = ContentValues().apply {
                        put(ContactsContract.Data.RAW_CONTACT_ID, rawContactId)
                        put(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                        put(ContactsContract.CommonDataKinds.Phone.NUMBER, contact.phoneNumber)
                        put(ContactsContract.CommonDataKinds.Phone.TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                        put(ContactsContract.CommonDataKinds.Phone.LABEL, sim.displayName)
                    }
                    context.contentResolver.insert(ContactsContract.Data.CONTENT_URI, phoneValues)
                    
                    true
                } else {
                    false
                }
            } else {
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error importing contact ${contact.displayName}", e)
            false
        }
    }
    
    /**
     * Kiểm tra quyền READ_PHONE_STATE
     */
    fun hasPhoneStatePermission(): Boolean {
        return context.checkSelfPermission(android.Manifest.permission.READ_PHONE_STATE) == 
               android.content.pm.PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Kiểm tra quyền READ_CONTACTS
     */
    fun hasContactsPermission(): Boolean {
        return context.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) == 
               android.content.pm.PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Kiểm tra quyền WRITE_CONTACTS
     */
    fun hasWriteContactsPermission(): Boolean {
        return context.checkSelfPermission(android.Manifest.permission.WRITE_CONTACTS) == 
               android.content.pm.PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Data class cho kết quả import
     */
    data class ImportResult(
        val results: MutableList<SIMImportResult> = mutableListOf(),
        var error: String? = null
    ) {
        fun addResult(simName: String, imported: Int, total: Int) {
            results.add(SIMImportResult(simName, imported, total))
        }
        
        val totalImported: Int
            get() = results.sumOf { it.imported }
        
        val totalContacts: Int
            get() = results.sumOf { it.total }
    }
    
    data class SIMImportResult(
        val simName: String,
        val imported: Int,
        val total: Int
    )
}
