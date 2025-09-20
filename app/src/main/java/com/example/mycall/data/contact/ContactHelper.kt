package com.example.mycall.data.contact

import android.content.Context
import android.database.Cursor
import android.provider.ContactsContract
import android.util.Log
import com.example.mycall.data.sim.SIMHelper

/**
 * ContactHelper để lấy danh sách liên lạc từ SIM và hệ thống
 */
class ContactHelper(private val context: Context) {
    
    private val simHelper = SIMHelper(context)
    
    companion object {
        private const val TAG = "ContactHelper"
    }
    
    /**
     * Lấy tất cả liên lạc từ SIM cụ thể
     * Note: Android không hỗ trợ lọc liên lạc theo SIM trực tiếp
     * Sẽ lấy tất cả liên lạc và gán SIM mặc định
     */
    fun getContactsFromSIM(simId: Int): List<Contact> {
        val contacts = mutableListOf<Contact>()
        
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
            ContactsContract.CommonDataKinds.Email.ADDRESS
        )
        
        // Lấy tất cả liên lạc (không thể lọc theo SIM)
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
            
            // Kiểm tra các index có hợp lệ không
            if (idIndex >= 0 && nameIndex >= 0 && numberIndex >= 0 && photoIndex >= 0) {
                while (it.moveToNext()) {
                    try {
                        val id = it.getLong(idIndex)
                        val displayName = it.getString(nameIndex) ?: "Không tên"
                        val phoneNumber = it.getString(numberIndex) ?: ""
                        val photoUri = it.getString(photoIndex)
                        
                        // Chỉ thêm liên lạc nếu có số điện thoại
                        if (phoneNumber.isNotEmpty()) {
                            val simName = simHelper.getAvailableSIMCards()
                                .find { sim -> sim.subscriptionId == simId }?.displayName ?: "SIM không xác định"
                            
                            val contact = Contact(
                                id = id,
                                displayName = displayName,
                                phoneNumber = phoneNumber,
                                simId = simId,
                                simName = simName,
                                photoUri = photoUri
                            )
                            
                            contacts.add(contact)
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error processing contact", e)
                        // Tiếp tục với liên lạc tiếp theo
                    }
                }
            } else {
                Log.e(TAG, "Invalid column indices")
            }
        }
        
        return contacts.distinctBy { it.phoneNumber } // Loại bỏ trùng lặp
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
        
        return allContacts.distinctBy { it.phoneNumber }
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
     * Data class cho thống kê liên lạc
     */
    data class ContactStatistics(
        val totalContacts: Int,
        val contactsBySIM: Map<String, Int>,
        val favoriteContacts: Int
    )
}
