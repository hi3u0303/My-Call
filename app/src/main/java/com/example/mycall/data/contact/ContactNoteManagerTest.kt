package com.example.mycall.data.contact

import android.content.Context
import android.util.Log
import kotlinx.coroutines.runBlocking

/**
 * Test class để kiểm tra chức năng ContactNoteManager
 * Chỉ sử dụng trong development, không cần thiết trong production
 */
class ContactNoteManagerTest(private val context: Context) {
    
    private val contactNoteManager = ContactNoteManager(context)
    
    companion object {
        private const val TAG = "ContactNoteManagerTest"
    }
    
    /**
     * Test lưu và lấy note cho một contact
     */
    fun testSaveAndGetNote(phoneNumber: String, testNote: String) {
        Log.d(TAG, "Testing save and get note for phone: $phoneNumber")
        
        runBlocking {
            try {
                // Test save note
                val saveResult = contactNoteManager.saveContactNoteByPhone(phoneNumber, testNote)
                Log.d(TAG, "Save note result: $saveResult")
                
                if (saveResult) {
                    // Test get note
                    val retrievedNote = contactNoteManager.getContactNoteByPhone(phoneNumber)
                    Log.d(TAG, "Retrieved note: $retrievedNote")
                    
                    if (retrievedNote == testNote) {
                        Log.d(TAG, "✅ Test PASSED: Note saved and retrieved successfully")
                    } else {
                        Log.e(TAG, "❌ Test FAILED: Retrieved note doesn't match saved note")
                    }
                } else {
                    Log.e(TAG, "❌ Test FAILED: Could not save note")
                }
            } catch (e: Exception) {
                Log.e(TAG, "❌ Test FAILED with exception", e)
            }
        }
    }
    
    /**
     * Test kiểm tra Google sync status
     */
    fun testGoogleSyncStatus(phoneNumber: String) {
        Log.d(TAG, "Testing Google sync status for phone: $phoneNumber")
        
        runBlocking {
            try {
                // Get contact ID first
                val contactId = contactNoteManager.getContactIdByPhone(phoneNumber)
                
                if (contactId != null) {
                    val isGoogleSynced = contactNoteManager.isContactSyncedWithGoogle(contactId)
                    Log.d(TAG, "Contact ID: $contactId, Google synced: $isGoogleSynced")
                    
                    val accountTypes = contactNoteManager.getContactAccountTypes(contactId)
                    Log.d(TAG, "Account types: $accountTypes")
                    
                    if (isGoogleSynced) {
                        Log.d(TAG, "✅ Contact is synced with Google Account")
                    } else {
                        Log.d(TAG, "ℹ️ Contact is not synced with Google Account")
                    }
                } else {
                    Log.e(TAG, "❌ Could not find contact ID for phone: $phoneNumber")
                }
            } catch (e: Exception) {
                Log.e(TAG, "❌ Test FAILED with exception", e)
            }
        }
    }
    
    /**
     * Test xóa note
     */
    fun testDeleteNote(phoneNumber: String) {
        Log.d(TAG, "Testing delete note for phone: $phoneNumber")
        
        runBlocking {
            try {
                val deleteResult = contactNoteManager.deleteContactNoteByPhone(phoneNumber)
                Log.d(TAG, "Delete note result: $deleteResult")
                
                if (deleteResult) {
                    // Verify note is deleted
                    val retrievedNote = contactNoteManager.getContactNoteByPhone(phoneNumber)
                    if (retrievedNote == null) {
                        Log.d(TAG, "✅ Test PASSED: Note deleted successfully")
                    } else {
                        Log.e(TAG, "❌ Test FAILED: Note still exists after deletion")
                    }
                } else {
                    Log.e(TAG, "❌ Test FAILED: Could not delete note")
                }
            } catch (e: Exception) {
                Log.e(TAG, "❌ Test FAILED with exception", e)
            }
        }
    }
    
    /**
     * Chạy tất cả tests
     */
    fun runAllTests(phoneNumber: String) {
        Log.d(TAG, "Running all ContactNoteManager tests for phone: $phoneNumber")
        
        val testNote = "Test note created at ${System.currentTimeMillis()}"
        
        // Test 1: Save and get note
        testSaveAndGetNote(phoneNumber, testNote)
        
        // Test 2: Check Google sync status
        testGoogleSyncStatus(phoneNumber)
        
        // Test 3: Delete note
        testDeleteNote(phoneNumber)
        
        Log.d(TAG, "All tests completed")
    }
}
