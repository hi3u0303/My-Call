package com.example.mycall.data.contact

import android.content.Context
import android.util.Log
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Cache để lưu trữ contacts và tránh load lại nhiều lần
 */
class ContactCache(private val context: Context) {
    
    private val contactsCache = ConcurrentHashMap<String, List<Contact>>()
    private val lastLoadTime = AtomicLong(0)
    private val contactHelper = ContactHelper(context)
    
    companion object {
        private const val TAG = "ContactCache"
        private const val CACHE_VALIDITY_DURATION = 5 * 60 * 1000L // 5 phút
    }
    
    /**
     * Lấy tất cả contacts với cache
     */
    fun getAllContacts(): List<Contact> {
        val currentTime = System.currentTimeMillis()
        
        // Kiểm tra cache có hợp lệ không
        if (isCacheValid(currentTime)) {
            Log.d(TAG, "Using cached contacts")
            return contactsCache["all"] ?: emptyList()
        }
        
        // Load mới và cache
        Log.d(TAG, "Loading fresh contacts")
        val contacts = contactHelper.getAllContactsOptimized()
        contactsCache["all"] = contacts
        lastLoadTime.set(currentTime)
        
        return contacts
    }
    
    /**
     * Lấy contacts theo SIM với cache
     */
    fun getContactsBySIM(simId: Int): List<Contact> {
        val cacheKey = "sim_$simId"
        val currentTime = System.currentTimeMillis()
        
        if (isCacheValid(currentTime) && contactsCache.containsKey(cacheKey)) {
            Log.d(TAG, "Using cached contacts for SIM $simId")
            return contactsCache[cacheKey] ?: emptyList()
        }
        
        Log.d(TAG, "Loading fresh contacts for SIM $simId")
        val contacts = contactHelper.getContactsFromSIM(simId)
        contactsCache[cacheKey] = contacts
        lastLoadTime.set(currentTime)
        
        return contacts
    }
    
    /**
     * Tìm kiếm contacts với cache
     */
    fun searchContacts(query: String): List<Contact> {
        val cacheKey = "search_$query"
        val currentTime = System.currentTimeMillis()
        
        if (isCacheValid(currentTime) && contactsCache.containsKey(cacheKey)) {
            Log.d(TAG, "Using cached search results for: $query")
            return contactsCache[cacheKey] ?: emptyList()
        }
        
        Log.d(TAG, "Performing fresh search for: $query")
        val allContacts = getAllContacts()
        val searchResults = allContacts.filter { contact ->
            contact.displayName.contains(query, ignoreCase = true) ||
            contact.phoneNumber.contains(query, ignoreCase = true)
        }
        
        contactsCache[cacheKey] = searchResults
        lastLoadTime.set(currentTime)
        
        return searchResults
    }
    
    /**
     * Kiểm tra cache có hợp lệ không
     */
    private fun isCacheValid(currentTime: Long): Boolean {
        return (currentTime - lastLoadTime.get()) < CACHE_VALIDITY_DURATION
    }
    
    /**
     * Xóa cache
     */
    fun clearCache() {
        Log.d(TAG, "Clearing contacts cache")
        contactsCache.clear()
        lastLoadTime.set(0)
    }
    
    /**
     * Xóa cache cho một key cụ thể
     */
    fun clearCacheForKey(key: String) {
        Log.d(TAG, "Clearing cache for key: $key")
        contactsCache.remove(key)
    }
    
    /**
     * Làm mới cache
     */
    fun refreshCache() {
        Log.d(TAG, "Refreshing contacts cache")
        clearCache()
        getAllContacts() // Load lại để cache
    }
    
    /**
     * Lấy thống kê cache
     */
    fun getCacheStats(): CacheStats {
        val currentTime = System.currentTimeMillis()
        val isValid = isCacheValid(currentTime)
        val age = currentTime - lastLoadTime.get()
        
        return CacheStats(
            isValid = isValid,
            age = age,
            size = contactsCache.size,
            keys = contactsCache.keys.toList()
        )
    }
    
    /**
     * Data class cho thống kê cache
     */
    data class CacheStats(
        val isValid: Boolean,
        val age: Long,
        val size: Int,
        val keys: List<String>
    )
}
