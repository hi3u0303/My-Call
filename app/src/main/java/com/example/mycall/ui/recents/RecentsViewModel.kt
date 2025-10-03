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
    
    init {
        _filterType.value = FilterType.ALL
        _searchQuery.value = ""
        loadCallLogs()
    }
    
    fun loadCallLogs() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val logs = recentsHelper.getCallLogs(100)
                allCallLogs = logs // Lưu danh sách gốc
                applyFilters() // Áp dụng filter hiện tại
            } catch (e: Exception) {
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
        
        val filteredLogs = allCallLogs.filter { callLog ->
            // Apply filter type
            val matchesFilter = when (currentFilter) {
                FilterType.ALL -> true
                FilterType.MISSED -> callLog.callType == RecentsHelper.CALL_TYPE_MISSED ||
                                   callLog.callType == RecentsHelper.CALL_TYPE_REJECTED
            }
            
            // Apply search query - tìm kiếm tên và số điện thoại
            val matchesSearch = if (currentQuery.trim().isBlank()) {
                true
            } else {
                val displayName = callLog.displayName?.trim() ?: ""
                val phoneNumber = callLog.phoneNumber.trim()
                val searchQuery = currentQuery.trim() // Trim query để tìm kiếm
                
                // Tìm kiếm trong tên hiển thị (không phân biệt hoa thường)
                val nameMatches = displayName.isNotEmpty() && 
                    displayName.contains(searchQuery, ignoreCase = true)
                
                // Tìm kiếm trong số điện thoại (loại bỏ các ký tự đặc biệt)
                val cleanPhoneNumber = phoneNumber.replace(Regex("[^0-9+]"), "")
                val cleanQuery = searchQuery.replace(Regex("[^0-9+]"), "")
                val phoneMatches = cleanPhoneNumber.isNotEmpty() && cleanQuery.isNotEmpty() &&
                    cleanPhoneNumber.contains(cleanQuery, ignoreCase = true)
                
                // Tìm kiếm trong số điện thoại gốc (có thể có dấu cách, dấu gạch ngang)
                val originalPhoneMatches = phoneNumber.contains(searchQuery, ignoreCase = true)
                
                // Tìm kiếm từng từ trong tên (để tìm "John" trong "John Smith")
                val wordMatches = if (displayName.isNotEmpty()) {
                    displayName.split("\\s+".toRegex()).any { word ->
                        word.contains(searchQuery, ignoreCase = true)
                    }
                } else false
                
                // Tìm kiếm multi-word: "John Smith" có thể tìm bằng "John Sm"
                val multiWordMatches = if (displayName.isNotEmpty() && searchQuery.contains(" ")) {
                    val queryWords = searchQuery.split("\\s+".toRegex()).filter { it.isNotEmpty() }
                    val nameWords = displayName.split("\\s+".toRegex())
                    
                    // Kiểm tra xem tất cả từ trong query có match với tên không
                    queryWords.all { queryWord ->
                        nameWords.any { nameWord ->
                            nameWord.contains(queryWord, ignoreCase = true)
                        }
                    }
                } else false
                
                val result = nameMatches || phoneMatches || originalPhoneMatches || wordMatches || multiWordMatches
                
                if (currentQuery.trim().isNotEmpty()) {
                    Log.d(TAG, "Search for '$searchQuery' in CallLog(name='$displayName', phone='$phoneNumber') -> " +
                        "nameMatches=$nameMatches, phoneMatches=$phoneMatches, originalPhoneMatches=$originalPhoneMatches, wordMatches=$wordMatches, multiWordMatches=$multiWordMatches, result=$result")
                }
                
                result
            }
            
            val finalResult = matchesFilter && matchesSearch
            finalResult
        }
        
        Log.d(TAG, "Filtered ${allCallLogs.size} logs to ${filteredLogs.size} results")
        _callLogs.value = filteredLogs
    }
    
    fun deleteCallLog(callLogId: Long) {
        viewModelScope.launch {
            val success = recentsHelper.deleteCallLog(callLogId)
            if (success) {
                loadCallLogs()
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
                loadCallLogs()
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
