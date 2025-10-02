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
    val simName: String
) : java.io.Serializable

/**
 * RecentsHelper để quản lý lịch sử cuộc gọi
 */
class RecentsHelper(private val context: Context) {
    
    private val simHelper = SIMHelper(context)
    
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
     * Lấy lịch sử cuộc gọi
     */
    fun getCallLogs(limit: Int = 50): List<CallLogEntry> {
        val callLogs = mutableListOf<CallLogEntry>()
        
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
            
            while (it.moveToNext()) {
                val id = it.getLong(idIndex)
                val phoneNumber = it.getString(numberIndex) ?: ""
                val displayName = it.getString(nameIndex)
                val callType = it.getInt(typeIndex)
                val date = it.getLong(dateIndex)
                val duration = it.getLong(durationIndex)
                val simId = it.getInt(simIdIndex)
                
                // Lấy tên SIM
                val simName = getSIMName(simId)
                
                // Nếu không có displayName từ cache, thử lookup từ Contacts
                val finalDisplayName = displayName ?: getContactName(phoneNumber)
                
                val callLog = CallLogEntry(
                    id = id,
                    phoneNumber = phoneNumber,
                    displayName = finalDisplayName,
                    callType = callType,
                    date = date,
                    duration = duration,
                    simId = simId,
                    simName = simName
                )
                
                callLogs.add(callLog)
            }
        }
        
        return callLogs
    }
    
    /**
     * Lấy lịch sử cuộc gọi theo số điện thoại
     */
    fun getCallLogsByNumber(phoneNumber: String): List<CallLogEntry> {
        val callLogs = mutableListOf<CallLogEntry>()
        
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
            
            while (it.moveToNext()) {
                val id = it.getLong(idIndex)
                val number = it.getString(numberIndex) ?: ""
                val displayName = it.getString(nameIndex)
                val callType = it.getInt(typeIndex)
                val date = it.getLong(dateIndex)
                val duration = it.getLong(durationIndex)
                val simId = it.getInt(simIdIndex)
                
                val simName = getSIMName(simId)
                
                // Nếu không có displayName từ cache, thử lookup từ Contacts
                val finalDisplayName = displayName ?: getContactName(number)
                
                val callLog = CallLogEntry(
                    id = id,
                    phoneNumber = number,
                    displayName = finalDisplayName,
                    callType = callType,
                    date = date,
                    duration = duration,
                    simId = simId,
                    simName = simName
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
     * Lấy tên SIM từ SIM ID
     */
    private fun getSIMName(simId: Int): String {
        val availableSIMs = simHelper.getAvailableSIMCards()
        val sim = availableSIMs.find { it.subscriptionId == simId }
        return sim?.displayName ?: "SIM không xác định"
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
