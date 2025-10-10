package com.example.mycall.ui.search

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.R
import com.example.mycall.data.contact.ContactSearchHelper
import com.example.mycall.data.contact.ContactSearchResult
import com.example.mycall.data.sim.SIMAccount
import com.example.mycall.data.sim.SIMHelper
import com.example.mycall.call.CallOutgoingManager
import com.example.mycall.ui.contacts.SIMSelectionDialog

class ContactSearchResultsActivity : AppCompatActivity() {

    private lateinit var textSearchQuery: TextView
    private lateinit var textResultsCount: TextView
    private lateinit var recyclerViewResults: RecyclerView
    private lateinit var layoutEmptyState: View
    
    private lateinit var contactSearchHelper: ContactSearchHelper
    private lateinit var simHelper: SIMHelper
    private lateinit var callOutgoingManager: CallOutgoingManager
    private lateinit var adapter: ContactSearchResultsAdapter
    
    private var searchQuery = ""
    private var searchResults = listOf<ContactSearchResult>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Enable edge-to-edge display
        WindowCompat.setDecorFitsSystemWindows(window, false)
        
        setContentView(R.layout.activity_contact_search_results)
        
        // Setup system window insets handling
        setupSystemWindowInsets()
        
        initViews()
        initHelpers()
        setupRecyclerView()
        handleIntent()
    }
    
    private fun initViews() {
        textSearchQuery = findViewById(R.id.text_search_query)
        textResultsCount = findViewById(R.id.text_results_count)
        recyclerViewResults = findViewById(R.id.recycler_view_results)
        layoutEmptyState = findViewById(R.id.layout_empty_state)
        
        // Setup toolbar
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back)
        toolbar.setNavigationOnClickListener { finish() }
    }
    
    private fun initHelpers() {
        contactSearchHelper = ContactSearchHelper(this)
        simHelper = SIMHelper(this)
        callOutgoingManager = CallOutgoingManager(this)
    }
    
    private fun setupRecyclerView() {
        adapter = ContactSearchResultsAdapter(
            onContactClick = { contact ->
                // Có thể mở chi tiết liên lạc hoặc thực hiện hành động khác
                Log.d("ContactSearchResults", "Contact clicked: ${contact.displayName}")
            },
            onCallClick = { contact ->
                makeCall(contact.phoneNumber)
            }
        )
        
        recyclerViewResults.layoutManager = LinearLayoutManager(this)
        recyclerViewResults.adapter = adapter
    }
    
    private fun handleIntent() {
        searchQuery = intent.getStringExtra(EXTRA_SEARCH_QUERY) ?: ""
        searchQuery = searchQuery.trim()
        
        if (searchQuery.isNotEmpty()) {
            performSearch()
        } else {
            showEmptyState()
        }
    }
    
    private fun performSearch() {
        textSearchQuery.text = "Tìm kiếm: $searchQuery"
        
        val rawResults = contactSearchHelper.searchContacts(searchQuery)
        
        // Áp dụng logic sắp xếp ưu tiên giống như KeypadFragment
        searchResults = sortSearchResultsByPriority(rawResults, searchQuery)
        
        if (searchResults.isNotEmpty()) {
            showResults()
        } else {
            showEmptyState()
        }
    }
    
    private fun showResults() {
        textResultsCount.text = "Tìm thấy ${searchResults.size} kết quả"
        textResultsCount.visibility = TextView.VISIBLE
        recyclerViewResults.visibility = RecyclerView.VISIBLE
        layoutEmptyState.visibility = View.GONE
        
        adapter.updateContacts(searchResults, searchQuery)
    }
    
    private fun showEmptyState() {
        textResultsCount.visibility = TextView.GONE
        recyclerViewResults.visibility = RecyclerView.GONE
        layoutEmptyState.visibility = View.VISIBLE
    }
    
    private fun makeCall(phoneNumber: String) {
        Log.d("ContactSearchResults", "Making call to: $phoneNumber")
        
        // Kiểm tra quyền CALL_PHONE
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Cần quyền gọi điện để thực hiện cuộc gọi", Toast.LENGTH_SHORT).show()
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CALL_PHONE), REQUEST_CALL_PERMISSION)
            return
        }

        // Kiểm tra có thể thực hiện cuộc gọi không
        if (!callOutgoingManager.canMakeCall(phoneNumber)) {
            val error = callOutgoingManager.getCallError(phoneNumber)
            Toast.makeText(this, error ?: "Không thể thực hiện cuộc gọi", Toast.LENGTH_LONG).show()
            return
        }
        
        // Kiểm tra số lượng SIM
        val availableSIMs = simHelper.getAvailableSIMCards()
        if (availableSIMs.size == 1) {
            // Chỉ có 1 SIM - tự động sử dụng luôn
            performCall(phoneNumber, availableSIMs[0])
        } else {
            // Nhiều SIM - hiển thị dialog chọn
            val dialog = SIMSelectionDialog(availableSIMs) { selectedSIM ->
                performCall(phoneNumber, selectedSIM)
            }
            dialog.show(supportFragmentManager, "sim_selection_search")
        }
    }
    
    /**
     * Thực hiện cuộc gọi với SIM đã chọn
     */
    private fun performCall(phoneNumber: String, simAccount: SIMAccount) {
        try {
            Log.d("ContactSearchResults", "Performing call to: $phoneNumber with SIM: ${simAccount.displayName}")
            
            val success = callOutgoingManager.makeOutgoingCall(
                phoneNumber = phoneNumber,
                callerDisplayName = null,
                simAccount = simAccount
            )
            
            if (success) {
                Log.d("ContactSearchResults", "Call initiated successfully")
                // Lưu SIM đã sử dụng cho số này
                simHelper.saveCustomSIM(phoneNumber, simAccount)
            } else {
                Toast.makeText(this, "Không thể thực hiện cuộc gọi", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Log.e("ContactSearchResults", "Error making call", e)
            Toast.makeText(this, "Lỗi khi thực hiện cuộc gọi: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            REQUEST_CALL_PERMISSION -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, "Đã cấp quyền gọi điện!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Cần quyền gọi điện để thực hiện cuộc gọi", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    
    /**
     * Sắp xếp kết quả tìm kiếm theo độ ưu tiên - giống logic trong KeypadFragment
     */
    private fun sortSearchResultsByPriority(results: List<ContactSearchResult>, searchQuery: String): List<ContactSearchResult> {
        if (results.isEmpty()) return results
        
        return results.sortedWith(compareByDescending<ContactSearchResult> { result ->
            // Ưu tiên cao nhất: số điện thoại bắt đầu bằng search query
            if (result.phoneNumber.startsWith(searchQuery, ignoreCase = true)) {
                1000 // Điểm cao nhất
            } else {
                // Tính điểm trùng khớp
                calculateMatchScore(result.phoneNumber, searchQuery)
            }
        }.thenBy { it.displayName }) // Sắp xếp phụ theo tên nếu điểm bằng nhau
    }
    
    /**
     * Tính điểm trùng khớp cho số điện thoại - giống logic trong KeypadFragment
     */
    private fun calculateMatchScore(phoneNumber: String, searchQuery: String): Int {
        val phoneLower = phoneNumber.lowercase().replace(Regex("[^0-9]"), "")
        val queryLower = searchQuery.lowercase().replace(Regex("[^0-9]"), "")
        
        if (queryLower.isEmpty()) return 0
        
        var score = 0
        var queryIndex = 0
        
        // Điểm cho các chữ số liên tiếp trùng khớp từ đầu
        for (i in phoneLower.indices) {
            if (queryIndex < queryLower.length && phoneLower[i] == queryLower[queryIndex]) {
                score += 10 // Điểm cao cho trùng khớp từ đầu
                queryIndex++
            } else if (queryIndex > 0) {
                // Điểm thấp hơn cho trùng khớp không liên tiếp
                if (phoneLower[i] == queryLower[queryIndex - 1]) {
                    score += 1
                }
            }
        }
        
        return score
    }
    
    private fun setupSystemWindowInsets() {
        val rootView = findViewById<android.view.ViewGroup>(android.R.id.content)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { view, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(insets.left, insets.top, insets.right, insets.bottom)
            windowInsets
        }
    }
    
    companion object {
        const val EXTRA_SEARCH_QUERY = "search_query"
        private const val REQUEST_CALL_PERMISSION = 2001
    }
}
