package com.example.mycall.ui.recents

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.mycall.call.CallLogEntry
import com.example.mycall.call.RecentsHelper
import kotlinx.coroutines.launch

class RecentsViewModel(application: Application) : AndroidViewModel(application) {

    private val recentsHelper = RecentsHelper(application.applicationContext)
    
    private val _callLogs = MutableLiveData<List<CallLogEntry>>()
    val callLogs: LiveData<List<CallLogEntry>> = _callLogs
    
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading
    
    private val _filterType = MutableLiveData<FilterType>()
    val filterType: LiveData<FilterType> = _filterType
    
    private val _searchQuery = MutableLiveData<String>()
    val searchQuery: LiveData<String> = _searchQuery
    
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
                _callLogs.value = logs
            } catch (e: Exception) {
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
        _searchQuery.value = query
        applyFilters()
    }
    
    private fun applyFilters() {
        val allLogs = _callLogs.value ?: return
        val currentFilter = _filterType.value ?: FilterType.ALL
        val currentQuery = _searchQuery.value ?: ""
        
        val filteredLogs = allLogs.filter { callLog ->
            // Apply filter type
            val matchesFilter = when (currentFilter) {
                FilterType.ALL -> true
                FilterType.MISSED -> callLog.callType == RecentsHelper.CALL_TYPE_MISSED || 
                                   callLog.callType == RecentsHelper.CALL_TYPE_REJECTED
            }
            
            // Apply search query
            val matchesSearch = if (currentQuery.isBlank()) {
                true
            } else {
                val displayName = callLog.displayName ?: ""
                val phoneNumber = callLog.phoneNumber
                displayName.contains(currentQuery, ignoreCase = true) ||
                phoneNumber.contains(currentQuery, ignoreCase = true)
            }
            
            matchesFilter && matchesSearch
        }
        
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
    
    fun markMissedCallsAsRead() {
        viewModelScope.launch {
            recentsHelper.markMissedCallsAsRead()
        }
    }
    
    enum class FilterType {
        ALL, MISSED
    }
}
