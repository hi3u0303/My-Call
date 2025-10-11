package com.example.mycall.ui.recents

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class RecentsViewModel(application: Application) : AndroidViewModel(application) {

    private val recentsHelper = RecentsHelper(application.applicationContext)
    
    companion object {
        private const val TAG = "RecentsViewModel"
        private const val CACHE_DURATION_MS = 120000L // 2 phút - tăng để giảm delay khi switch tab
    }
    
    private val _callLogs = MutableLiveData<List<CallLogEntry>>()
    val callLogs: LiveData<List<CallLogEntry>> = _callLogs
    
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading
    
    private val _filterType = MutableLiveData<FilterType>()
    val filterType: LiveData<FilterType> = _filterType
    
    private val _searchQuery = MutableLiveData<String>()
    val searchQuery: LiveData<String> = _searchQuery
    
    // Lưu trữ danh sách gốc để có thể filter lại
    private var allCallLogs: List<CallLogEntry> = emptyList()
    
    // Cache để tránh load lại không cần thiết
    private var lastLoadTime: Long = 0L
    private var isDataLoaded = false
    
    init {
        _filterType.value = FilterType.ALL
        _searchQuery.value = ""
        loadCallLogs()
    }
    
    fun loadCallLogs(forceRefresh: Boolean = false) {
        val currentTime = System.currentTimeMillis()
        
        // Nếu đã có data và không yêu cầu force refresh, chỉ cần re-apply filters
        if (!forceRefresh && isDataLoaded && allCallLogs.isNotEmpty()) {
            val cacheAge = currentTime - lastLoadTime
            if (cacheAge <= CACHE_DURATION_MS) {
                Log.d(TAG, "Using cached data (${cacheAge}ms old, ${allCallLogs.size} items)")
                applyFilters() // Chỉ apply filter lại, không cần load từ database
                return
            }
        }
        
        // Load data từ database
        viewModelScope.launch {
            _isLoading.value = true
            try {
                Log.d(TAG, "Loading call logs from database...")
                val startTime = System.currentTimeMillis()
                
                // Giảm từ 100 xuống 50 để load nhanh hơn
                val logs = recentsHelper.getCallLogs(50)
                allCallLogs = logs // Lưu danh sách gốc
                isDataLoaded = true
                lastLoadTime = currentTime
                
                val loadTime = System.currentTimeMillis() - startTime
                Log.d(TAG, "Loaded ${logs.size} call logs in ${loadTime}ms")
                
                applyFilters() // Áp dụng filter hiện tại
            } catch (e: Exception) {
                Log.e(TAG, "Error loading call logs", e)
                allCallLogs = emptyList()
                _callLogs.value = emptyList()
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun setFilterType(filterType: FilterType) {
        _filterType.value = filterType
        applyFilters()
    }
    
    fun setSearchQuery(query: String) {
        Log.d(TAG, "Setting search query: '$query'")
        _searchQuery.value = query
        applyFilters()
    }
    
    fun clearSearch() {
        _searchQuery.value = ""
        applyFilters()
    }
    
    private fun applyFilters() {
        val currentFilter = _filterType.value ?: FilterType.ALL
        val currentQuery = _searchQuery.value ?: ""
        
        Log.d(TAG, "Applying filters - Query: '$currentQuery', Filter: $currentFilter, Total logs: ${allCallLogs.size}")
        
        // Tối ưu: Nếu không có filter và search, trả về toàn bộ danh sách
        if (currentFilter == FilterType.ALL && currentQuery.trim().isBlank()) {
            _callLogs.value = allCallLogs
            return
        }
        
        val filteredLogs = allCallLogs.filter { callLog ->
            // Apply filter type
            val matchesFilter = when (currentFilter) {
                FilterType.ALL -> true
                FilterType.MISSED -> callLog.callType == RecentsHelper.CALL_TYPE_MISSED ||
                                   callLog.callType == RecentsHelper.CALL_TYPE_REJECTED
            }
            
            // Apply search query - tối ưu hóa logic tìm kiếm
            val matchesSearch = if (currentQuery.trim().isBlank()) {
                true
            } else {
                val displayName = callLog.displayName?.trim() ?: ""
                val phoneNumber = callLog.phoneNumber.trim()
                val searchQuery = currentQuery.trim()
                
                // Tối ưu: Kiểm tra tên trước (nhanh nhất)
                val nameMatches = displayName.isNotEmpty() && 
                    displayName.contains(searchQuery, ignoreCase = true)
                
                if (nameMatches) return@filter true
                
                // Tối ưu: Kiểm tra số điện thoại gốc trước
                val originalPhoneMatches = phoneNumber.contains(searchQuery, ignoreCase = true)
                if (originalPhoneMatches) return@filter true
                
                // Chỉ thực hiện các phép tính phức tạp nếu cần thiết
                if (searchQuery.length >= 2) { // Chỉ tìm kiếm phức tạp với query dài
                    // Tìm kiếm trong số điện thoại (loại bỏ các ký tự đặc biệt)
                    val cleanPhoneNumber = phoneNumber.replace(Regex("[^0-9+]"), "")
                    val cleanQuery = searchQuery.replace(Regex("[^0-9+]"), "")
                    val phoneMatches = cleanPhoneNumber.isNotEmpty() && cleanQuery.isNotEmpty() &&
                        cleanPhoneNumber.contains(cleanQuery, ignoreCase = true)
                    
                    if (phoneMatches) return@filter true
                    
                    // Tìm kiếm từng từ trong tên (chỉ khi có tên)
                    if (displayName.isNotEmpty()) {
                        val wordMatches = displayName.split("\\s+".toRegex()).any { word ->
                            word.contains(searchQuery, ignoreCase = true)
                        }
                        if (wordMatches) return@filter true
                        
                        // Tìm kiếm multi-word (chỉ khi query có khoảng trắng)
                        if (searchQuery.contains(" ")) {
                            val queryWords = searchQuery.split("\\s+".toRegex()).filter { it.isNotEmpty() }
                            val nameWords = displayName.split("\\s+".toRegex())
                            
                            val multiWordMatches = queryWords.all { queryWord ->
                                nameWords.any { nameWord ->
                                    nameWord.contains(queryWord, ignoreCase = true)
                                }
                            }
                            if (multiWordMatches) return@filter true
                        }
                    }
                }
                
                false
            }
            
            matchesFilter && matchesSearch
        }
        
        Log.d(TAG, "Filtered ${allCallLogs.size} logs to ${filteredLogs.size} results")
        _callLogs.value = filteredLogs
    }
    
    fun deleteCallLog(callLogId: Long) {
        viewModelScope.launch {
            val success = recentsHelper.deleteCallLog(callLogId)
            if (success) {
                loadCallLogs(forceRefresh = true) // Force refresh sau khi xóa
            }
        }
    }
    
    fun deleteMultipleCallLogs(callLogIds: Set<Long>) {
        viewModelScope.launch {
            var successCount = 0
            callLogIds.forEach { callLogId ->
                if (recentsHelper.deleteCallLog(callLogId)) {
                    successCount++
                }
            }
            if (successCount > 0) {
                loadCallLogs(forceRefresh = true) // Force refresh sau khi xóa
            }
        }
    }
    
    fun markMissedCallsAsRead() {
        viewModelScope.launch {
            recentsHelper.markMissedCallsAsRead()
        }
    }
    
    /**
     * Refresh SIM cache để đảm bảo dữ liệu SIM luôn cập nhật
     */
    fun refreshSIMCache() {
        recentsHelper.refreshSIMCache()
    }
    
    enum class FilterType {
        ALL, MISSED
    }
}
