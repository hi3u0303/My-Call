package com.example.mycall.ui.recents

import android.content.Context
import android.database.Cursor
import android.provider.CallLog
import android.provider.ContactsContract
import android.util.Log
import com.example.mycall.data.sim.SIMHelper

/**
 * Data class để lưu thông tin cuộc gọi
 */
data class CallLogEntry(
    val id: Long,
    val phoneNumber: String,
    val displayName: String?,
    val callType: Int, // CallLog.Calls.INCOMING_TYPE, OUTGOING_TYPE, MISSED_TYPE
    val date: Long,
    val duration: Long,
    val simId: Int,
    val simName: String,
    val photoUri: String? = null // URI của ảnh contact từ database
) : java.io.Serializable

/**
 * RecentsHelper để quản lý lịch sử cuộc gọi
 */
class RecentsHelper(private val context: Context) {
    
    private val simHelper = SIMHelper(context)
    
    // Cache SIM data để tránh gọi getAvailableSIMCards() nhiều lần
    private var cachedSIMCards: List<com.example.mycall.data.sim.SIMAccount>? = null
    
    companion object {
        private const val TAG = "RecentsHelper"
        
        // Call types
        const val CALL_TYPE_INCOMING = CallLog.Calls.INCOMING_TYPE
        const val CALL_TYPE_OUTGOING = CallLog.Calls.OUTGOING_TYPE
        const val CALL_TYPE_MISSED = CallLog.Calls.MISSED_TYPE
        const val CALL_TYPE_REJECTED = CallLog.Calls.REJECTED_TYPE
        const val CALL_TYPE_BLOCKED = CallLog.Calls.BLOCKED_TYPE
        const val CALL_TYPE_ANSWERED_EXTERNALLY = CallLog.Calls.ANSWERED_EXTERNALLY_TYPE
    }
    
    /**
     * Lấy lịch sử cuộc gọi - TỐI ƯU HÓA HIỆU SUẤT
     */
    fun getCallLogs(limit: Int = 50): List<CallLogEntry> {
        val startTime = System.currentTimeMillis()
        val callLogs = mutableListOf<CallLogEntry>()
        
        // TỐI ƯU: Cache SIM data một lần duy nhất
        if (cachedSIMCards == null) {
            cachedSIMCards = simHelper.getAvailableSIMCards()
        }
        
        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
            CallLog.Calls.PHONE_ACCOUNT_ID
        )
        
        val cursor: Cursor? = try {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                "${CallLog.Calls.DATE} DESC LIMIT $limit"
            )
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission denied for call log", e)
            null
        }
        
        cursor?.use {
            val idIndex = it.getColumnIndex(CallLog.Calls._ID)
            val numberIndex = it.getColumnIndex(CallLog.Calls.NUMBER)
            val nameIndex = it.getColumnIndex(CallLog.Calls.CACHED_NAME)
            val typeIndex = it.getColumnIndex(CallLog.Calls.TYPE)
            val dateIndex = it.getColumnIndex(CallLog.Calls.DATE)
            val durationIndex = it.getColumnIndex(CallLog.Calls.DURATION)
            val simIdIndex = it.getColumnIndex(CallLog.Calls.PHONE_ACCOUNT_ID)
            
            // TỐI ƯU: Batch process để giảm số lần gọi getContactName và getContactPhotoUri
            val contactLookupMap = mutableMapOf<String, String?>()
            val photoLookupMap = mutableMapOf<String, String?>()
            
            while (it.moveToNext()) {
                val id = it.getLong(idIndex)
                val phoneNumber = it.getString(numberIndex) ?: ""
                val displayName = it.getString(nameIndex)
                val callType = it.getInt(typeIndex)
                val date = it.getLong(dateIndex)
                val duration = it.getLong(durationIndex)
                val simId = it.getInt(simIdIndex)
                
                // TỐI ƯU: Sử dụng cached SIM data thay vì gọi getAvailableSIMCards() mỗi lần
                val simName = getSIMNameFromCache(simId)
                
                // TỐI ƯU: Chỉ lookup contact nếu thực sự cần thiết và chưa có trong cache
                val finalDisplayName = if (displayName != null) {
                    displayName
                } else {
                    contactLookupMap[phoneNumber] ?: run {
                        val contactName = getContactName(phoneNumber)
                        contactLookupMap[phoneNumber] = contactName
                        contactName
                    }
                }
                
                // TỐI ƯU: Chỉ lookup photo URI nếu có display name (contact tồn tại)
                val photoUri = if (finalDisplayName != null) {
                    photoLookupMap[phoneNumber] ?: run {
                        val uri = getContactPhotoUri(phoneNumber)
                        photoLookupMap[phoneNumber] = uri
                        uri
                    }
                } else {
                    null
                }
                
                val callLog = CallLogEntry(
                    id = id,
                    phoneNumber = phoneNumber,
                    displayName = finalDisplayName,
                    callType = callType,
                    date = date,
                    duration = duration,
                    simId = simId,
                    simName = simName,
                    photoUri = photoUri
                )
                
                callLogs.add(callLog)
            }
        }
        
        val loadTime = System.currentTimeMillis() - startTime
        Log.d(TAG, "Loaded ${callLogs.size} call logs in ${loadTime}ms")
        
        return callLogs
    }
    
    /**
     * Lấy lịch sử cuộc gọi theo số điện thoại - TỐI ƯU HÓA HIỆU SUẤT
     */
    fun getCallLogsByNumber(phoneNumber: String): List<CallLogEntry> {
        val callLogs = mutableListOf<CallLogEntry>()
        
        // TỐI ƯU: Cache SIM data một lần duy nhất
        if (cachedSIMCards == null) {
            cachedSIMCards = simHelper.getAvailableSIMCards()
        }
        
        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
            CallLog.Calls.PHONE_ACCOUNT_ID
        )
        
        val selection = "${CallLog.Calls.NUMBER} = ?"
        val selectionArgs = arrayOf(phoneNumber)
        
        val cursor: Cursor? = try {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                "${CallLog.Calls.DATE} DESC"
            )
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission denied for call log", e)
            null
        }
        
        cursor?.use {
            val idIndex = it.getColumnIndex(CallLog.Calls._ID)
            val numberIndex = it.getColumnIndex(CallLog.Calls.NUMBER)
            val nameIndex = it.getColumnIndex(CallLog.Calls.CACHED_NAME)
            val typeIndex = it.getColumnIndex(CallLog.Calls.TYPE)
            val dateIndex = it.getColumnIndex(CallLog.Calls.DATE)
            val durationIndex = it.getColumnIndex(CallLog.Calls.DURATION)
            val simIdIndex = it.getColumnIndex(CallLog.Calls.PHONE_ACCOUNT_ID)
            
            // Cache để tránh lookup nhiều lần
            var cachedDisplayName: String? = null
            var cachedPhotoUri: String? = null
            
            while (it.moveToNext()) {
                val id = it.getLong(idIndex)
                val number = it.getString(numberIndex) ?: ""
                val displayName = it.getString(nameIndex)
                val callType = it.getInt(typeIndex)
                val date = it.getLong(dateIndex)
                val duration = it.getLong(durationIndex)
                val simId = it.getInt(simIdIndex)
                
                // TỐI ƯU: Sử dụng cached SIM data
                val simName = getSIMNameFromCache(simId)
                
                // TỐI ƯU: Chỉ lookup contact nếu thực sự cần thiết và cache kết quả
                val finalDisplayName = displayName ?: cachedDisplayName ?: run {
                    val contactName = getContactName(number)
                    cachedDisplayName = contactName
                    contactName
                }
                
                // TỐI ƯU: Chỉ lookup photo URI nếu có display name và cache kết quả
                val photoUri = if (finalDisplayName != null) {
                    cachedPhotoUri ?: run {
                        val uri = getContactPhotoUri(number)
                        cachedPhotoUri = uri
                        uri
                    }
                } else {
                    null
                }
                
                val callLog = CallLogEntry(
                    id = id,
                    phoneNumber = number,
                    displayName = finalDisplayName,
                    callType = callType,
                    date = date,
                    duration = duration,
                    simId = simId,
                    simName = simName,
                    photoUri = photoUri
                )
                
                callLogs.add(callLog)
            }
        }
        
        return callLogs
    }
    
    /**
     * Lấy số lượng cuộc gọi nhỡ
     */
    fun getMissedCallCount(): Int {
        val cursor: Cursor? = try {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(CallLog.Calls._ID),
                "${CallLog.Calls.TYPE} = ? AND ${CallLog.Calls.IS_READ} = ?",
                arrayOf(CallLog.Calls.MISSED_TYPE.toString(), "0"),
                null
            )
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission denied for call log", e)
            null
        }
        
        return cursor?.count ?: 0
    }
    
    /**
     * Đánh dấu cuộc gọi nhỡ đã đọc
     */
    fun markMissedCallsAsRead() {
        try {
            context.contentResolver.update(
                CallLog.Calls.CONTENT_URI,
                android.content.ContentValues().apply {
                    put(CallLog.Calls.IS_READ, 1)
                },
                "${CallLog.Calls.TYPE} = ? AND ${CallLog.Calls.IS_READ} = ?",
                arrayOf(CallLog.Calls.MISSED_TYPE.toString(), "0")
            )
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission denied for call log", e)
        }
    }
    
    /**
     * Xóa lịch sử cuộc gọi
     */
    fun deleteCallLog(callLogId: Long): Boolean {
        return try {
            val deletedRows = context.contentResolver.delete(
                CallLog.Calls.CONTENT_URI,
                "${CallLog.Calls._ID} = ?",
                arrayOf(callLogId.toString())
            )
            deletedRows > 0
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission denied for call log", e)
            false
        }
    }
    
    /**
     * Xóa tất cả lịch sử cuộc gọi
     */
    fun deleteAllCallLogs(): Boolean {
        return try {
            val deletedRows = context.contentResolver.delete(
                CallLog.Calls.CONTENT_URI,
                null,
                null
            )
            deletedRows > 0
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission denied for call log", e)
            false
        }
    }
    
    /**
     * Lấy tên SIM từ SIM ID - TỐI ƯU HÓA với cache
     */
    private fun getSIMName(simId: Int): String {
        val availableSIMs = simHelper.getAvailableSIMCards()
        val sim = availableSIMs.find { it.subscriptionId == simId }
        return sim?.displayName ?: "SIM card not identified"
    }
    
    /**
     * Lấy tên SIM từ cache - TỐI ƯU HIỆU SUẤT
     */
    private fun getSIMNameFromCache(simId: Int): String {
        val sim = cachedSIMCards?.find { it.subscriptionId == simId }
        return sim?.displayName ?: "SIM card not identified"
    }
    
    /**
     * Refresh SIM cache khi cần thiết
     */
    fun refreshSIMCache() {
        cachedSIMCards = simHelper.getAvailableSIMCards()
    }
    
    /**
     * Lấy tên contact từ số điện thoại
     */
    private fun getContactName(phoneNumber: String): String? {
        if (phoneNumber.isBlank()) return null
        
        val uri = ContactsContract.PhoneLookup.CONTENT_FILTER_URI.buildUpon()
            .appendPath(phoneNumber).build()
        
        val cursor: Cursor? = try {
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission denied for contacts", e)
            null
        }
        
        return cursor?.use {
            if (it.moveToFirst()) {
                val nameIndex = it.getColumnIndex(ContactsContract.PhoneLookup.DISPLAY_NAME)
                if (nameIndex >= 0) {
                    it.getString(nameIndex)
                } else null
            } else null
        }
    }
    
    /**
     * Lấy photo URI của contact từ số điện thoại
     */
    private fun getContactPhotoUri(phoneNumber: String): String? {
        if (phoneNumber.isBlank()) return null
        
        try {
            // Chuẩn hóa số điện thoại
            val normalizedPhone = phoneNumber.replace(Regex("[\\s-()]"), "")
            
            // Tìm PHOTO_URI từ phone number
            val lookupUri = ContactsContract.PhoneLookup.CONTENT_FILTER_URI
            val phoneUri = android.net.Uri.withAppendedPath(lookupUri, android.net.Uri.encode(normalizedPhone))
            
            val lookupProjection = arrayOf(
                ContactsContract.PhoneLookup._ID,
                ContactsContract.PhoneLookup.PHOTO_URI
            )
            
            context.contentResolver.query(phoneUri, lookupProjection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val photoUriString = cursor.getString(1)
                    if (!photoUriString.isNullOrEmpty()) {
                        Log.d(TAG, "Found photo URI: $photoUriString for $phoneNumber")
                        return photoUriString
                    }
                }
            }
            
            Log.d(TAG, "No photo URI found for phone number: $phoneNumber")
            return null
            
        } catch (e: Exception) {
            Log.e(TAG, "Error getting contact photo URI", e)
            return null
        }
    }
    
    /**
     * Lấy thống kê cuộc gọi
     */
    fun getCallStatistics(): CallStatistics {
        val allCalls = getCallLogs(1000) // Lấy 1000 cuộc gọi gần nhất
        
        val incomingCalls = allCalls.count { it.callType == CALL_TYPE_INCOMING }
        val outgoingCalls = allCalls.count { it.callType == CALL_TYPE_OUTGOING }
        val missedCalls = allCalls.count { it.callType == CALL_TYPE_MISSED }
        val totalDuration = allCalls.sumOf { it.duration }
        
        return CallStatistics(
            totalCalls = allCalls.size,
            incomingCalls = incomingCalls,
            outgoingCalls = outgoingCalls,
            missedCalls = missedCalls,
            totalDuration = totalDuration
        )
    }
    
    /**
     * Data class cho thống kê cuộc gọi
     */
    data class CallStatistics(
        val totalCalls: Int,
        val incomingCalls: Int,
        val outgoingCalls: Int,
        val missedCalls: Int,
        val totalDuration: Long
    )
}
