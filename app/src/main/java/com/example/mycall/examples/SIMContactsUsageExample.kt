package com.example.mycall.examples

import android.content.Context
import com.example.mycall.data.contact.ContactHelper
import com.example.mycall.data.sim.SIMContactsImporter
import com.example.mycall.data.sim.SIMContactsFilter
import com.example.mycall.utils.PermissionHelper
import android.util.Log

/**
 * Example class minh họa cách sử dụng SIM contacts
 */
class SIMContactsUsageExample(private val context: Context) {
    
    private val contactHelper = ContactHelper(context)
    private val permissionHelper = PermissionHelper(context)
    private val simContactsImporter = SIMContactsImporter(context)
    private val simContactsFilter = SIMContactsFilter(context)
    
    companion object {
        private const val TAG = "SIMContactsExample"
    }
    
    /**
     * Example: Import danh bạ từ SIM vào hệ thống
     */
    fun importSIMContactsExample() {
        Log.d(TAG, "=== Import SIM Contacts Example ===")
        
        // Kiểm tra quyền trước
        if (!permissionHelper.hasAllSIMContactsPermissions()) {
            Log.e(TAG, "Missing required permissions")
            return
        }
        
        // Import tất cả danh bạ từ SIM
        val importResult = contactHelper.importSIMContactsToSystem()
        
        Log.d(TAG, "Import completed:")
        Log.d(TAG, "Total imported: ${importResult.totalImported}")
        Log.d(TAG, "Total contacts: ${importResult.totalContacts}")
        
        importResult.results.forEach { result ->
            Log.d(TAG, "SIM ${result.simName}: ${result.imported}/${result.total} contacts imported")
        }
        
        if (importResult.error != null) {
            Log.e(TAG, "Import error: ${importResult.error}")
        }
    }
    
    /**
     * Example: Lấy danh bạ từ SIM với filter
     */
    fun getSIMContactsWithFilterExample() {
        Log.d(TAG, "=== Get SIM Contacts with Filter Example ===")
        
        // Lấy tất cả SIM contacts với filter (không loại bỏ trùng lặp)
        val allSIMContacts = contactHelper.getAllSIMContactsWithFilter(removeDuplicates = false)
        Log.d(TAG, "Total SIM contacts (with duplicates): ${allSIMContacts.size}")
        
        // Lấy SIM contacts với loại bỏ trùng lặp
        val allSIMContactsDeduped = contactHelper.getAllSIMContactsWithFilter(removeDuplicates = true)
        Log.d(TAG, "Total SIM contacts (deduplicated): ${allSIMContactsDeduped.size}")
        
        // Lấy SIM contacts theo SIM ID
        val sim1Contacts = contactHelper.getSIMContactsBySIMIdWithFilter(0, removeDuplicates = false)
        val sim2Contacts = contactHelper.getSIMContactsBySIMIdWithFilter(1, removeDuplicates = false)
        
        Log.d(TAG, "SIM 1 contacts: ${sim1Contacts.size}")
        Log.d(TAG, "SIM 2 contacts: ${sim2Contacts.size}")
        
        // Hiển thị một số contacts
        allSIMContacts.take(5).forEach { contact ->
            Log.d(TAG, "Contact: ${contact.displayName} - ${contact.phoneNumber} (${contact.simName})")
        }
    }
    
    /**
     * Example: Lấy thống kê SIM contacts
     */
    fun getSIMContactsStatisticsExample() {
        Log.d(TAG, "=== SIM Contacts Statistics Example ===")
        
        val statistics = contactHelper.getSIMContactsStatistics()
        
        Log.d(TAG, "Total contacts: ${statistics.totalContacts}")
        Log.d(TAG, "Available SIMs: ${statistics.availableSIMs}")
        
        statistics.contactsBySIM.forEach { (simId, count) ->
            Log.d(TAG, "SIM $simId: $count contacts")
        }
    }
    
    /**
     * Example: Kiểm tra quyền và trạng thái
     */
    fun checkPermissionsExample() {
        Log.d(TAG, "=== Check Permissions Example ===")
        
        val permissionStatus = permissionHelper.getPermissionStatus()
        
        Log.d(TAG, "Phone State Permission: ${permissionStatus.hasPhoneState}")
        Log.d(TAG, "Contacts Permission: ${permissionStatus.hasContacts}")
        Log.d(TAG, "Write Contacts Permission: ${permissionStatus.hasWriteContacts}")
        Log.d(TAG, "Call Phone Permission: ${permissionStatus.hasCallPhone}")
        Log.d(TAG, "Call Log Permission: ${permissionStatus.hasCallLog}")
        
        Log.d(TAG, "All SIM Contacts Permissions: ${permissionStatus.hasAllSIMContactsPermissions}")
        Log.d(TAG, "All Dialer Permissions: ${permissionStatus.hasAllDialerPermissions}")
        
        if (permissionStatus.missingSIMContactsPermissions.isNotEmpty()) {
            Log.w(TAG, "Missing SIM contacts permissions: ${permissionStatus.missingSIMContactsPermissions}")
        }
        
        if (permissionStatus.missingDialerPermissions.isNotEmpty()) {
            Log.w(TAG, "Missing dialer permissions: ${permissionStatus.missingDialerPermissions}")
        }
    }
    
    /**
     * Example: Sử dụng SIMHelper với SubscriptionManager
     */
    fun useSIMHelperExample() {
        Log.d(TAG, "=== SIM Helper Example ===")
        
        val simHelper = com.example.mycall.data.sim.SIMHelper(context)
        
        // Lấy danh sách SIM với SubscriptionManager
        val availableSIMs = simHelper.getSIMInfoWithSubscriptionManager()
        Log.d(TAG, "Available SIMs: ${availableSIMs.size}")
        
        availableSIMs.forEach { sim ->
            Log.d(TAG, "SIM: ${sim.displayName} (ID: ${sim.subscriptionId})")
            Log.d(TAG, "  Carrier: ${sim.carrierName}")
            Log.d(TAG, "  Phone: ${sim.phoneNumber}")
            Log.d(TAG, "  Active: ${sim.isActive}")
        }
        
        // Kiểm tra Dual SIM
        val isDualSIM = simHelper.isDualSIM()
        Log.d(TAG, "Is Dual SIM: $isDualSIM")
        
        // Lấy SIM mặc định
        val defaultSIM = simHelper.getDefaultSIMForCall()
        Log.d(TAG, "Default SIM: ${defaultSIM.displayName}")
    }
    
    /**
     * Example: Workflow hoàn chỉnh
     */
    fun completeWorkflowExample() {
        Log.d(TAG, "=== Complete Workflow Example ===")
        
        // 1. Kiểm tra quyền
        if (!permissionHelper.hasAllSIMContactsPermissions()) {
            Log.e(TAG, "Missing permissions, cannot proceed")
            return
        }
        
        // 2. Import danh bạ từ SIM
        Log.d(TAG, "Step 1: Importing SIM contacts...")
        val importResult = contactHelper.importSIMContactsToSystem()
        Log.d(TAG, "Imported ${importResult.totalImported} contacts")
        
        // 3. Lấy danh bạ với filter
        Log.d(TAG, "Step 2: Getting SIM contacts with filter...")
        val simContacts = contactHelper.getAllSIMContactsWithFilter()
        Log.d(TAG, "Found ${simContacts.size} SIM contacts")
        
        // 4. Lấy thống kê
        Log.d(TAG, "Step 3: Getting statistics...")
        val statistics = contactHelper.getSIMContactsStatistics()
        Log.d(TAG, "Statistics: ${statistics.totalContacts} total contacts")
        
        // 5. Hiển thị kết quả
        Log.d(TAG, "Step 4: Displaying results...")
        simContacts.take(3).forEach { contact ->
            Log.d(TAG, "Contact: ${contact.displayName} - ${contact.phoneNumber} (${contact.simName})")
        }
        
        Log.d(TAG, "Workflow completed successfully!")
    }
}
