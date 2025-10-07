package com.example.mycall.utils

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import android.util.Log
import com.example.mycall.data.ContactInfo
import com.example.mycall.data.sim.SIMHelper
import java.io.InputStream

/**
 * Helper class để tìm kiếm contact từ cả SIM và hệ thống
 */
class ContactLookupHelper(private val context: Context) {
    
    private val simHelper = SIMHelper(context)
    private val contentResolver: ContentResolver = context.contentResolver
    
    companion object {
        private const val TAG = "ContactLookupHelper"
    }
    
    /**
     * Tìm kiếm contact từ cả SIM và hệ thống theo số điện thoại
     * Ưu tiên: SIM contacts -> System contacts
     */
    fun findContactInfo(phoneNumber: String?): ContactInfo {
        if (phoneNumber.isNullOrEmpty()) return ContactInfo(null, null, null)
        
        Log.d(TAG, "🔍 SEARCHING CONTACT FOR: $phoneNumber")
        
        // 1. Tìm kiếm trong SIM contacts trước
        val simContactInfo = findContactInSIM(phoneNumber)
        if (simContactInfo.name != null) {
            Log.d(TAG, "✅ FOUND IN SIM: ${simContactInfo.name}")
            return simContactInfo
        }
        
        // 2. Tìm kiếm trong system contacts
        val systemContactInfo = findContactInSystem(phoneNumber)
        if (systemContactInfo.name != null) {
            Log.d(TAG, "✅ FOUND IN SYSTEM: ${systemContactInfo.name}")
            return systemContactInfo
        }
        
        Log.d(TAG, "❌ NO CONTACT FOUND FOR: $phoneNumber")
        return ContactInfo(null, null, null)
    }
    
    /**
     * Tìm kiếm contact trong SIM
     */
    private fun findContactInSIM(phoneNumber: String): ContactInfo {
        Log.d(TAG, "🔍 Searching in SIM contacts...")
        
        try {
            // Chuẩn hóa số điện thoại
            val normalizedNumber = normalizePhoneNumber(phoneNumber)
            
            // Tìm kiếm trong tất cả SIM
            val availableSIMs = simHelper.getAvailableSIMCards()
            for (sim in availableSIMs) {
                val contactInfo = searchContactInSIM(sim.subscriptionId, normalizedNumber)
                if (contactInfo.name != null) {
                    Log.d(TAG, "Found in SIM ${sim.displayName}: ${contactInfo.name}")
                    return contactInfo
                }
            }
            
            // Thử tìm kiếm với các biến thể số
            val phoneVariants = generatePhoneVariants(phoneNumber)
            for (variant in phoneVariants) {
                for (sim in availableSIMs) {
                    val contactInfo = searchContactInSIM(sim.subscriptionId, variant)
                    if (contactInfo.name != null) {
                        Log.d(TAG, "Found in SIM ${sim.displayName} with variant $variant: ${contactInfo.name}")
                        return contactInfo
                    }
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error searching SIM contacts: ${e.message}")
        }
        
        return ContactInfo(null, null, null)
    }
    
    /**
     * Tìm kiếm contact trong hệ thống
     */
    private fun findContactInSystem(phoneNumber: String): ContactInfo {
        Log.d(TAG, "🔍 Searching in system contacts...")
        
        try {
            val normalizedNumber = normalizePhoneNumber(phoneNumber)
            
            // Tìm kiếm với số gốc
            var contactInfo = searchContactInSystem(normalizedNumber)
            if (contactInfo.name != null) {
                return contactInfo
            }
            
            // Thử tìm kiếm với các biến thể số
            val phoneVariants = generatePhoneVariants(phoneNumber)
            for (variant in phoneVariants) {
                contactInfo = searchContactInSystem(variant)
                if (contactInfo.name != null) {
                    Log.d(TAG, "Found in system with variant $variant: ${contactInfo.name}")
                    return contactInfo
                }
            }
            
            // Thử tìm kiếm với phương pháp khác - tìm kiếm trực tiếp trong Contacts
            contactInfo = searchContactDirectly(phoneNumber)
            if (contactInfo.name != null) {
                Log.d(TAG, "Found in system with direct search: ${contactInfo.name}")
                return contactInfo
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error searching system contacts: ${e.message}")
        }
        
        return ContactInfo(null, null, null)
    }
    
    /**
     * Tìm kiếm contact trong SIM cụ thể
     */
    private fun searchContactInSIM(simId: Int, phoneNumber: String): ContactInfo {
        try {
            val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
                ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID
            )
            
            // Tìm kiếm trong SIM contacts
            val selection = "${ContactsContract.CommonDataKinds.Phone.NUMBER} = ? AND ${ContactsContract.CommonDataKinds.Phone.TYPE} = ?"
            val selectionArgs = arrayOf(phoneNumber, (simId + 1).toString()) // SIM type starts from 1
            
            val cursor = contentResolver.query(uri, projection, selection, selectionArgs, null)
            
            cursor?.use {
                if (it.moveToFirst()) {
                    val nameIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    val photoUriIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
                    val photoThumbnailUriIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)
                    
                    val name = if (nameIndex >= 0) it.getString(nameIndex) else null
                    val photoUri = if (photoUriIndex >= 0) it.getString(photoUriIndex) else null
                    val photoThumbnailUri = if (photoThumbnailUriIndex >= 0) it.getString(photoThumbnailUriIndex) else null
                    
                    val finalPhotoUri = photoUri ?: photoThumbnailUri
                    val photoBitmap = if (finalPhotoUri != null) {
                        loadContactPhoto(finalPhotoUri)
                    } else null
                    
                    return ContactInfo(name, finalPhotoUri, photoBitmap)
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error searching SIM contact: ${e.message}")
        }
        
        return ContactInfo(null, null, null)
    }
    
    /**
     * Tìm kiếm contact trong hệ thống
     */
    private fun searchContactInSystem(phoneNumber: String): ContactInfo {
        try {
            Log.d(TAG, "🔍 Searching system contacts for: $phoneNumber")
            
            // Sử dụng PhoneLookup.CONTENT_FILTER_URI với số điện thoại
            val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(phoneNumber))
            val projection = arrayOf(
                ContactsContract.PhoneLookup.DISPLAY_NAME,
                ContactsContract.PhoneLookup.PHOTO_URI,
                ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI
            )
            
            val cursor = contentResolver.query(uri, projection, null, null, null)
            
            cursor?.use {
                Log.d(TAG, "System contact cursor count: ${it.count}")
                if (it.moveToFirst()) {
                    val nameIndex = it.getColumnIndex(ContactsContract.PhoneLookup.DISPLAY_NAME)
                    val photoUriIndex = it.getColumnIndex(ContactsContract.PhoneLookup.PHOTO_URI)
                    val photoThumbnailUriIndex = it.getColumnIndex(ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI)
                    
                    val name = if (nameIndex >= 0) it.getString(nameIndex) else null
                    val photoUri = if (photoUriIndex >= 0) it.getString(photoUriIndex) else null
                    val photoThumbnailUri = if (photoThumbnailUriIndex >= 0) it.getString(photoThumbnailUriIndex) else null
                    
                    val finalPhotoUri = photoUri ?: photoThumbnailUri
                    val photoBitmap = if (finalPhotoUri != null) {
                        loadContactPhoto(finalPhotoUri)
                    } else null
                    
                    Log.d(TAG, "✅ Found system contact: $name")
                    return ContactInfo(name, finalPhotoUri, photoBitmap)
                } else {
                    Log.d(TAG, "❌ No system contact found for: $phoneNumber")
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error searching system contact: ${e.message}")
        }
        
        return ContactInfo(null, null, null)
    }
    
    /**
     * Tìm kiếm contact trực tiếp trong Contacts
     */
    private fun searchContactDirectly(phoneNumber: String): ContactInfo {
        try {
            Log.d(TAG, "🔍 Direct search in contacts for: $phoneNumber")
            
            val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
                ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID
            )
            
            // Tìm kiếm với số điện thoại chính xác
            val selection = "${ContactsContract.CommonDataKinds.Phone.NUMBER} = ?"
            val selectionArgs = arrayOf(phoneNumber)
            
            val cursor = contentResolver.query(uri, projection, selection, selectionArgs, null)
            
            cursor?.use {
                Log.d(TAG, "Direct contact cursor count: ${it.count}")
                if (it.moveToFirst()) {
                    val nameIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    val photoUriIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
                    val photoThumbnailUriIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)
                    
                    val name = if (nameIndex >= 0) it.getString(nameIndex) else null
                    val photoUri = if (photoUriIndex >= 0) it.getString(photoUriIndex) else null
                    val photoThumbnailUri = if (photoThumbnailUriIndex >= 0) it.getString(photoThumbnailUriIndex) else null
                    
                    val finalPhotoUri = photoUri ?: photoThumbnailUri
                    val photoBitmap = if (finalPhotoUri != null) {
                        loadContactPhoto(finalPhotoUri)
                    } else null
                    
                    Log.d(TAG, "✅ Found direct contact: $name")
                    return ContactInfo(name, finalPhotoUri, photoBitmap)
                } else {
                    Log.d(TAG, "❌ No direct contact found for: $phoneNumber")
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error in direct contact search: ${e.message}")
        }
        
        return ContactInfo(null, null, null)
    }
    
    /**
     * Chuẩn hóa số điện thoại
     */
    private fun normalizePhoneNumber(phoneNumber: String): String {
        return phoneNumber.replace(Regex("[^0-9+]"), "")
    }
    
    /**
     * Tạo các biến thể số điện thoại để tìm kiếm
     */
    private fun generatePhoneVariants(phoneNumber: String): List<String> {
        val variants = mutableListOf<String>()
        val normalized = normalizePhoneNumber(phoneNumber)
        
        variants.add(normalized)
        
        // Thêm mã quốc gia Việt Nam nếu chưa có
        if (!normalized.startsWith("+")) {
            variants.add("+84$normalized")
            variants.add("84$normalized")
        }
        
        // Loại bỏ mã quốc gia nếu có
        if (normalized.startsWith("+84")) {
            variants.add(normalized.substring(3))
        }
        if (normalized.startsWith("84") && normalized.length > 10) {
            variants.add(normalized.substring(2))
        }
        
        return variants.distinct()
    }
    
    /**
     * Load ảnh contact từ URI
     */
    private fun loadContactPhoto(photoUri: String): Bitmap? {
        return try {
            val inputStream: InputStream? = contentResolver.openInputStream(Uri.parse(photoUri))
            inputStream?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading contact photo: ${e.message}")
            null
        }
    }
    
    /**
     * Lấy tên contact để hiển thị trên answer slider
     */
    fun getContactDisplayName(phoneNumber: String?): String {
        if (phoneNumber.isNullOrEmpty()) return "Slide to answer"
        
        val contactInfo = findContactInfo(phoneNumber)
        return if (contactInfo.name != null) {
            "Slide to answer ${contactInfo.name}"
        } else {
            "Slide to answer"
        }
    }
    
    /**
     * Debug method để kiểm tra tất cả contacts trong hệ thống
     */
    fun debugAllContacts() {
        try {
            Log.d(TAG, "🔍 DEBUG: Listing all contacts...")
            
            val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            
            val cursor = contentResolver.query(uri, projection, null, null, null)
            
            cursor?.use {
                Log.d(TAG, "Total contacts count: ${it.count}")
                var count = 0
                while (it.moveToNext() && count < 10) { // Chỉ hiển thị 10 contacts đầu tiên
                    val nameIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    
                    val name = if (nameIndex >= 0) it.getString(nameIndex) else "Unknown"
                    val number = if (numberIndex >= 0) it.getString(numberIndex) else "Unknown"
                    
                    Log.d(TAG, "Contact $count: $name - $number")
                    count++
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error debugging contacts: ${e.message}")
        }
    }
}
