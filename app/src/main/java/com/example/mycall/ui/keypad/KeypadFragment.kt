package com.example.mycall.ui.keypad

import android.Manifest
import android.content.Intent
import android.provider.ContactsContract
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.telecom.TelecomManager
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.widget.Toast
import android.os.Vibrator
import android.os.VibrationEffect
import android.content.Context
import android.content.res.Configuration
// Removed unused imports for responsive sizing
import androidx.core.app.ActivityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.mycall.R
import com.example.mycall.data.sim.SIMAccount
import com.example.mycall.data.sim.SIMHelper
import com.example.mycall.data.contact.ContactSearchHelper
import com.example.mycall.data.contact.ContactSearchResult
import com.example.mycall.call.CallOutgoingManager
import com.example.mycall.databinding.FragmentKeypadBinding
import com.example.mycall.ui.search.ContactSearchResultsActivity
import com.example.mycall.ui.permission.PermissionHelper
import com.example.mycall.utils.AvatarHelper
import com.example.mycall.utils.SoundManager
import com.example.mycall.utils.VibrationManager
import com.example.mycall.MainActivity

class KeypadFragment : Fragment() {

    private var _binding: FragmentKeypadBinding? = null
    private val binding get() = _binding ?: throw IllegalStateException("Binding is null. Fragment may be destroyed.")
    
    private lateinit var phoneNumberTextView: TextView
    private lateinit var simHelper: SIMHelper
    private lateinit var callOutgoingManager: CallOutgoingManager
    private lateinit var contactSearchHelper: ContactSearchHelper
    private lateinit var avatarHelper: AvatarHelper
    private lateinit var soundManager: SoundManager
    private lateinit var vibrationManager: VibrationManager
    private var phoneNumber = ""
    private var availableSIMs = listOf<SIMAccount>()
    private var searchResults = listOf<ContactSearchResult>()
    private var isContactSelected = false // Cờ để ngăn tìm kiếm lại sau khi chọn liên hệ
    
    // Hằng số
    private val MAX_PHONE_DIGITS = 13
    private val DELETE_DELAY_MS = 100L // Thời gian trễ khi giữ nút xóa
    private val DELETE_REPEAT_DELAY_MS = 50L // Thời gian trễ giữa các lần xóa liên tục
    
    // Xử lý nút xóa
    private var deleteHandler: Handler? = null
    private var deleteRunnable: Runnable? = null
    private var isDeletePressed = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val keypadViewModel =
            ViewModelProvider(this).get(KeypadViewModel::class.java)

        _binding = FragmentKeypadBinding.inflate(inflater, container, false)
        val root: View = binding.root

        phoneNumberTextView = binding.textPhoneNumber
        simHelper = SIMHelper(requireContext())
        callOutgoingManager = CallOutgoingManager(requireContext())
        contactSearchHelper = ContactSearchHelper(requireContext())
        avatarHelper = AvatarHelper(requireContext())
        soundManager = SoundManager.getInstance(requireContext())
        vibrationManager = VibrationManager.getInstance(requireContext())
        
        // Khôi phục số điện thoại từ ViewModel nếu có
        restorePhoneNumberFromViewModel(keypadViewModel)
        
        // Responsive sizing được xử lý bằng XML và dimens
        
        // Thiết lập xử lý system window insets
        setupSystemWindowInsets()
        
        // Guideline positioning được xử lý bằng XML
        
        setupKeypadButtons()
        setupActionButtons()
        setupSearchResultViews()
        loadSIMData()
        
        // Xử lý intent từ activity nếu có
        handleIntentFromActivity()

        return root
    }
    
    /**
     * Xử lý intent từ activity để có thể được chọn làm dialer mặc định
     */
    private fun handleIntentFromActivity() {
        val activity = requireActivity()
        val intent = activity.intent
        
        Log.d("KeypadFragment", "Handling intent: ${intent.action}")
        Log.d("KeypadFragment", "Intent data: ${intent.data}")
        
        when (intent.action) {
            Intent.ACTION_DIAL, Intent.ACTION_VIEW -> {
                // Lấy số điện thoại từ intent
                val number = getPhoneNumberFromIntent(intent)
                Log.d("KeypadFragment", "Phone number from intent: $number")
                
                if (number != null) {
                    phoneNumber = number
                    updatePhoneNumberDisplay()
                }
            }
            Intent.ACTION_CALL -> {
                // Xử lý call trực tiếp
                val number = getPhoneNumberFromIntent(intent)
                if (number != null) {
                    phoneNumber = number
                    updatePhoneNumberDisplay()
                    makeCallFromIntent(phoneNumber)
                }
            }
        }
    }
    
    private fun getPhoneNumberFromIntent(intent: Intent): String? {
        val data = intent.data
        return when {
            data != null && data.scheme == "tel" -> {
                data.schemeSpecificPart
            }
            intent.hasExtra(Intent.EXTRA_PHONE_NUMBER) -> {
                intent.getStringExtra(Intent.EXTRA_PHONE_NUMBER)
            }
            else -> null
        }
    }
    
    private fun makeCallFromIntent(phoneNumber: String) {
        Log.d("KeypadFragment", "=== MAKING CALL FROM INTENT TO: $phoneNumber ===")
        
        // Kiểm tra quyền CALL_PHONE
        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            Log.w("KeypadFragment", "Missing CALL_PHONE permission")
            Toast.makeText(context, "Phone permission required to make calls", Toast.LENGTH_SHORT).show()
            PermissionHelper.requestRequiredPermissions(requireActivity(), REQUEST_CALL_PERMISSION)
            return
        }

        // Kiểm tra có thể thực hiện cuộc gọi không
        if (!callOutgoingManager.canMakeCall(phoneNumber)) {
            val error = callOutgoingManager.getCallError(phoneNumber)
            Toast.makeText(context, error ?: "Unable to make call", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Kiểm tra số lượng SIM
        if (availableSIMs.size == 1) {
            // Chỉ có 1 SIM - tự động sử dụng luôn
            performCallFromIntent(phoneNumber, availableSIMs[0])
        } else {
            // Nhiều SIM - hiển thị dialog chọn
            val dialog = SIMSelectionDialog(availableSIMs) { selectedSIM ->
                performCallFromIntent(phoneNumber, selectedSIM)
            }
            dialog.show(parentFragmentManager, "sim_selection_intent")
        }
    }
    
    /**
     * Thực hiện cuộc gọi từ intent với SIM đã chọn
     */
    private fun performCallFromIntent(phoneNumber: String, simAccount: SIMAccount) {
        try {
            Log.d("KeypadFragment", "Performing call from intent: $phoneNumber with SIM: ${simAccount.displayName}")
            
            val success = callOutgoingManager.makeOutgoingCall(
                phoneNumber = phoneNumber,
                callerDisplayName = null,
                simAccount = simAccount
            )
            
            if (success) {
                Log.d("KeypadFragment", "Call from intent initiated successfully")
                // Refresh RecentsFragment nếu có để cập nhật danh sách cuộc gọi
                refreshRecentsFragmentIfNeeded()
            } else {
                Toast.makeText(context, "Unable to make call", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Log.e("KeypadFragment", "Error making call from intent", e)
            Toast.makeText(context, "Error making call: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupKeypadButtons() {
        val recyclerView = binding.recyclerKeypad
        val adapter = KeypadAdapter { digit ->
            // Phát âm thanh click và rung trước khi thêm số
            android.util.Log.d("KeypadFragment", "Keypad button clicked: $digit")
            soundManager.playKeyClickSound()
            vibrationManager.vibrateButtonClick()
            addDigit(digit)
        }
        
        // Sử dụng GridLayoutManager với 3 cột
        recyclerView.layoutManager = GridLayoutManager(requireContext(), 3)
        recyclerView.adapter = adapter
        
        // Tối ưu performance
        recyclerView.setHasFixedSize(true)
        recyclerView.setItemViewCacheSize(12) // Cache cho 12 buttons
    }

    private fun setupActionButtons() {
        binding.btnCall.setOnClickListener {
            if (phoneNumber.isNotEmpty()) {
                // Phát âm thanh click và rung cho nút gọi
                soundManager.playCallSound()
                vibrationManager.vibrateImportantButton()
                // Luôn hiển thị dialog chọn SIM trước khi gọi
                showSIMSelectionDialog()
            }
        }

        // Cải thiện nút xóa với chức năng giữ để xóa nhanh
        binding.btnDelete.setOnClickListener {
            // Phát âm thanh click và rung cho nút xóa
            soundManager.playDeleteSound()
            vibrationManager.vibrateButtonClick()
            deleteLastDigit()
        }
        
        // Xử lý giữ nút xóa để xóa liên tục
        binding.btnDelete.setOnLongClickListener {
            // Rung khi giữ nút xóa
            vibrationManager.vibrateLongPress()
            startContinuousDelete()
            true
        }
        
        // Xử lý sự kiện touch để phát hiện khi thả tay ra khỏi nút delete
        binding.btnDelete.setOnTouchListener { _, event ->
            when (event.action) {
                android.view.MotionEvent.ACTION_UP, 
                android.view.MotionEvent.ACTION_CANCEL -> {
                    // Dừng xóa liên tục khi thả tay ra
                    stopContinuousDelete()
                    false
                }
                else -> false
            }
        }
        
        // Add Contact button
        binding.btnAddContact.setOnClickListener {
            openAddContactActivity()
        }
    }
    
    private fun setupSearchResultViews() {
        // Click listener cho contact search result - nhập số điện thoại vào keypad
        binding.layoutContactSearchResult.setOnClickListener {
            if (searchResults.isNotEmpty()) {
                // Sử dụng cùng logic tìm kết quả tốt nhất như trong updateSearchResultViews
                val bestResult = findBestSearchResult(searchResults, phoneNumber)
                // Nhập số điện thoại vào keypad thay vì gọi ngay
                phoneNumber = bestResult.phoneNumber
                updatePhoneNumberDisplay()
                // Lưu số điện thoại vào ViewModel
                savePhoneNumberToViewModel()
                // Đánh dấu đã chọn contact để ngăn tìm kiếm lại
                isContactSelected = true
                
                // Kiểm tra lại xem còn kết quả trùng hợp nữa không
                checkRemainingSearchResults()
            }
        }
        
        // Click listener cho "more results" layout
        binding.layoutMoreResults.setOnClickListener {
            openSearchResultsActivity()
        }

    }
    
    private fun loadSIMData() {
        if (checkPermissions()) {
            availableSIMs = simHelper.getAvailableSIMCards()
            updateCallButton()
        } else {
            requestPermissions()
        }
    }
    
    private fun updateCallButton() {
        if (simHelper.isDualSIM()) {
            // Hiển thị 2 nút gọi cho Dual SIM
            // Note: Cần tìm button bằng findViewById thay vì binding
            // TODO: Thêm nút gọi SIM 2
        } else {
            // Note: Cần tìm button bằng findViewById thay vì binding
        }
    }

    private fun addDigit(digit: String) {
        // Kiểm tra giới hạn số điện thoại
        if (phoneNumber.length >= MAX_PHONE_DIGITS) {
            // Rung điện thoại khi vượt quá giới hạn
            vibratePhone()
            return
        }
        
        // Reset flag khi người dùng thay đổi số điện thoại
        isContactSelected = false
        
        phoneNumber += digit
        updatePhoneNumberDisplay()
        performContactSearch()
        
        // Lưu số điện thoại vào ViewModel
        savePhoneNumberToViewModel()
    }

    private fun deleteLastDigit() {
        if (phoneNumber.isNotEmpty()) {
            // Reset flag khi người dùng thay đổi số điện thoại
            isContactSelected = false
            
            phoneNumber = phoneNumber.dropLast(1)
            updatePhoneNumberDisplay()
            performContactSearch()
            
            // Lưu số điện thoại vào ViewModel
            savePhoneNumberToViewModel()
        }
    }

    private fun updatePhoneNumberDisplay() {
        phoneNumberTextView.text = phoneNumber
        updateAddContactButtonVisibility()
    }
    
    private fun showSIMSelectionDialog() {
        // Kiểm tra số lượng SIM
        if (availableSIMs.size == 1) {
            // Chỉ có 1 SIM - tự động sử dụng luôn
            makeCall(phoneNumber, availableSIMs[0])
            return
        }
        
        // Nhiều SIM - hiển thị dialog chọn
        val dialog = SIMSelectionDialog(availableSIMs) { selectedSIM ->
            makeCall(phoneNumber, selectedSIM)
        }
        dialog.show(parentFragmentManager, "sim_selection")
    }

    private fun makeCall(phoneNumber: String, simAccount: SIMAccount) {
        // Kiểm tra có thể thực hiện cuộc gọi không
        if (!callOutgoingManager.canMakeCall(phoneNumber)) {
            val error = callOutgoingManager.getCallError(phoneNumber)
            Toast.makeText(context, error ?: "Unable to make call", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Thực hiện cuộc gọi đi
        val success = callOutgoingManager.makeOutgoingCall(
            phoneNumber = phoneNumber,
            callerDisplayName = null,
            simAccount = simAccount
        )
        
        if (success) {
            // Refresh RecentsFragment nếu có để cập nhật danh sách cuộc gọi
            refreshRecentsFragmentIfNeeded()
        } else {
            Toast.makeText(context, "Unable to make call", Toast.LENGTH_SHORT).show()
        }
    }
    
    /**
     * Refresh RecentsFragment nếu nó đang được hiển thị
     */
    private fun refreshRecentsFragmentIfNeeded() {
        try {
            val activity = requireActivity()
            if (activity is com.example.mycall.MainActivity) {
                // Sử dụng phương thức từ MainActivity để refresh RecentsFragment
                activity.refreshRecentsFragmentIfNeeded()
            }
        } catch (e: Exception) {
            // Ignore errors - không quan trọng nếu không thể refresh
            android.util.Log.d("KeypadFragment", "Could not refresh RecentsFragment", e)
        }
    }
    
    
    private fun checkPermissions(): Boolean {
        return ActivityCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    private fun checkCallPermission(): Boolean {
        return ActivityCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    private fun requestPermissions() {
        ActivityCompat.requestPermissions(
            requireActivity(),
            arrayOf(Manifest.permission.READ_PHONE_STATE),
            REQUEST_PERMISSIONS
        )
    }
    
    private fun requestCallPermission() {
        ActivityCompat.requestPermissions(
            requireActivity(),
            arrayOf(Manifest.permission.CALL_PHONE),
            REQUEST_CALL_PERMISSION
        )
    }
    
    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            REQUEST_PERMISSIONS -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    loadSIMData()
                } else {
                    Toast.makeText(context, "SIM information access permission required", Toast.LENGTH_SHORT).show()
                }
            }
            REQUEST_CALL_PERMISSION -> {
                if (PermissionHelper.isPermissionGranted(grantResults)) {
                    Toast.makeText(context, "Phone permission granted!", Toast.LENGTH_SHORT).show()
                    // Thử gọi lại nếu có số điện thoại từ intent
                    if (phoneNumber.isNotEmpty()) {
                        makeCallFromIntent(phoneNumber)
                    }
                } else {
                    Toast.makeText(context, "Phone permission required to make calls", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Dừng xóa liên tục nếu đang chạy
        stopContinuousDelete()
        _binding = null
    }
    
    override fun onPause() {
        super.onPause()
        // Dừng xóa liên tục khi fragment bị pause
        stopContinuousDelete()
    }
    
    private fun openAddContactActivity(phoneNumber: String? = null) {
        // Chuyển tới ứng dụng thêm liên lạc mặc định của điện thoại
        val intent = Intent(Intent.ACTION_INSERT)
        intent.type = "vnd.android.cursor.dir/contact"
        
        // Truyền số điện thoại hiện tại nếu có
        val numberToPass = phoneNumber ?: this.phoneNumber
        if (numberToPass.isNotEmpty()) {
            intent.putExtra(ContactsContract.Intents.Insert.PHONE, numberToPass)
        }
        startActivity(intent)
    }
    
    /**
     * Lọc bỏ các ký tự đặc biệt khỏi số điện thoại, chỉ giữ lại số
     */
    private fun normalizePhoneNumber(phoneNumber: String): String {
        return phoneNumber.replace(Regex("[^0-9]"), "")
    }
    
    private fun performContactSearch() {
        if (phoneNumber.isEmpty()) {
            hideSearchResults()
            return
        }
        
        // Nếu đã chọn contact, không tìm kiếm lại
        if (isContactSelected) {
            hideSearchResults()
            return
        }
        
        try {
            // Sử dụng số điện thoại đã lọc để tìm kiếm
            val normalizedPhoneNumber = normalizePhoneNumber(phoneNumber)
            searchResults = contactSearchHelper.searchContacts(normalizedPhoneNumber)
            updateSearchResultViews()
        } catch (e: Exception) {
            Log.e("KeypadFragment", "Error performing contact search", e)
            hideSearchResults()
        }
    }
    
    private fun updateSearchResultViews() {
        if (searchResults.isEmpty()) {
            hideSearchResults()
            return
        }
        
        // Tìm kết quả tốt nhất - ưu tiên số điện thoại trùng khớp từ đầu
        val bestResult = findBestSearchResult(searchResults, phoneNumber)
        binding.textContactName.text = bestResult.displayName
        
        // Làm đậm phần số điện thoại đang nhập
        val highlightedNumber = highlightPhoneNumber(bestResult.phoneNumber, phoneNumber)
        binding.textContactNumber.text = highlightedNumber
        
        // Set avatar
        avatarHelper.setupAvatar(binding.imgContactIcon, bestResult.displayName, bestResult.photoUri)
        
        // Hiển thị layout kết quả tìm kiếm
        binding.layoutContactSearchResult.visibility = View.VISIBLE
        
        // Hiển thị "X more" nếu có nhiều hơn 1 kết quả
        if (searchResults.size > 1) {
            val moreCount = searchResults.size - 1
            binding.textMoreResults.text = "$moreCount more..."
            binding.layoutMoreResults.visibility = View.VISIBLE
            // Hiển thị divider khi có more results
            binding.dividerContactMore.visibility = View.VISIBLE
            // Cập nhật màu icon theo dark mode
            updateMoreResultsIconColor()
        } else {
            binding.layoutMoreResults.visibility = View.GONE
            // Ẩn divider khi không có more results
            binding.dividerContactMore.visibility = View.GONE
        }
        
        // Keypad position is now fixed by guideline, no need to adjust
        Log.d("KeypadFragment", "Search results updated - keypad position remains fixed")
    }
    
    /**
     * Tìm kết quả tìm kiếm tốt nhất - ưu tiên số điện thoại trùng khớp từ đầu
     */
    private fun findBestSearchResult(results: List<ContactSearchResult>, searchQuery: String): ContactSearchResult {
        if (results.isEmpty()) {
            throw IllegalArgumentException("Results list cannot be empty")
        }
        
        if (results.size == 1) {
            return results.first()
        }
        
        // Lọc search query để so sánh
        val normalizedSearchQuery = normalizePhoneNumber(searchQuery)
        
        // Tìm kết quả có số điện thoại bắt đầu bằng search query đã lọc
        val exactStartMatch = results.find { result ->
            val normalizedPhone = normalizePhoneNumber(result.phoneNumber)
            normalizedPhone.startsWith(normalizedSearchQuery, ignoreCase = true)
        }
        
        if (exactStartMatch != null) {
            Log.d("KeypadFragment", "Found exact start match: ${exactStartMatch.phoneNumber}")
            return exactStartMatch
        }
        
        // Nếu không có kết quả bắt đầu bằng search query, tìm kết quả có độ trùng khớp cao nhất
        val bestMatch = results.maxByOrNull { result ->
            calculateMatchScore(result.phoneNumber, searchQuery)
        }
        
        Log.d("KeypadFragment", "Found best match: ${bestMatch?.phoneNumber} with score: ${bestMatch?.let { calculateMatchScore(it.phoneNumber, searchQuery) }}")
        return bestMatch ?: results.first()
    }
    
    /**
     * Tính điểm trùng khớp cho số điện thoại
     */
    private fun calculateMatchScore(phoneNumber: String, searchQuery: String): Int {
        // Sử dụng hàm normalizePhoneNumber để lọc số điện thoại
        val normalizedPhone = normalizePhoneNumber(phoneNumber)
        val normalizedQuery = normalizePhoneNumber(searchQuery)
        
        if (normalizedQuery.isEmpty()) return 0
        
        var score = 0
        var queryIndex = 0
        
        // Điểm cho các chữ số liên tiếp trùng khớp từ đầu
        for (i in normalizedPhone.indices) {
            if (queryIndex < normalizedQuery.length && normalizedPhone[i] == normalizedQuery[queryIndex]) {
                score += 10 // Điểm cao cho trùng khớp từ đầu
                queryIndex++
            } else if (queryIndex > 0) {
                // Điểm thấp hơn cho trùng khớp không liên tiếp
                if (normalizedPhone[i] == normalizedQuery[queryIndex - 1]) {
                    score += 1
                }
            }
        }
        
        return score
    }
    
    /**
     * Đổi màu phần số điện thoại trùng khớp với số đang nhập
     * Màu trắng trong dark mode, màu đen trong light mode
     */
    private fun highlightPhoneNumber(fullNumber: String, searchQuery: String): CharSequence {
        if (searchQuery.isEmpty()) return fullNumber
        
        val spannableString = android.text.SpannableString(fullNumber)
        
        // Lọc số điện thoại để tìm vị trí trùng khớp
        val normalizedFullNumber = normalizePhoneNumber(fullNumber)
        val normalizedSearchQuery = normalizePhoneNumber(searchQuery)
        
        // Tìm vị trí của search query đã lọc trong số điện thoại đã lọc
        val startIndex = normalizedFullNumber.indexOf(normalizedSearchQuery)
        if (startIndex != -1) {
            // Tìm vị trí tương ứng trong số điện thoại gốc
            var originalStartIndex = 0
            var normalizedIndex = 0
            
            for (i in fullNumber.indices) {
                if (normalizedIndex == startIndex) {
                    originalStartIndex = i
                    break
                }
                if (fullNumber[i].isDigit()) {
                    normalizedIndex++
                }
            }
            
            // Tìm vị trí kết thúc trong số điện thoại gốc
            var originalEndIndex = originalStartIndex
            var remainingChars = normalizedSearchQuery.length
            
            for (i in originalStartIndex until fullNumber.length) {
                if (remainingChars <= 0) break
                if (fullNumber[i].isDigit()) {
                    remainingChars--
                }
                originalEndIndex = i + 1
            }
            
            // Kiểm tra dark mode và chọn màu phù hợp
            val nightModeFlags = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            val isDarkMode = nightModeFlags == Configuration.UI_MODE_NIGHT_YES
            val highlightColor = if (isDarkMode) {
                android.graphics.Color.WHITE
            } else {
                android.graphics.Color.BLACK
            }
            
            spannableString.setSpan(
                android.text.style.ForegroundColorSpan(highlightColor),
                originalStartIndex,
                originalEndIndex,
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        
        return spannableString
    }
    
    private fun hideSearchResults() {
        binding.layoutContactSearchResult.visibility = View.GONE
        binding.layoutMoreResults.visibility = View.GONE
        binding.dividerContactMore.visibility = View.GONE
        searchResults = emptyList()
        
        // Keypad position is now fixed by guideline, no need to adjust
        Log.d("KeypadFragment", "Search results hidden - keypad position remains fixed")
    }
    
    /**
     * Kiểm tra xem còn kết quả trùng hợp nữa không sau khi chọn contact
     */
    private fun checkRemainingSearchResults() {
        try {
            // Tìm kiếm lại với số điện thoại hiện tại
            val newSearchResults = contactSearchHelper.searchContacts(phoneNumber)
            
            if (newSearchResults.isEmpty()) {
                // Không còn kết quả nào, ẩn tất cả
                hideSearchResults()
                Log.d("KeypadFragment", "No remaining search results - hiding all")
            } else if (newSearchResults.size == 1) {
                // Chỉ còn 1 kết quả, ẩn "more results" và divider
                binding.layoutMoreResults.visibility = View.GONE
                binding.dividerContactMore.visibility = View.GONE
                Log.d("KeypadFragment", "Only 1 remaining result - hiding more results and divider")
            } else {
                // Còn nhiều kết quả, cập nhật số lượng và hiển thị divider
                val moreCount = newSearchResults.size - 1
                binding.textMoreResults.text = "$moreCount more..."
                binding.layoutMoreResults.visibility = View.VISIBLE
                binding.dividerContactMore.visibility = View.VISIBLE
                // Cập nhật màu icon theo dark mode
                updateMoreResultsIconColor()
                Log.d("KeypadFragment", "$moreCount more results remaining - showing divider")
            }
        } catch (e: Exception) {
            Log.e("KeypadFragment", "Error checking remaining search results", e)
            // Nếu có lỗi, ẩn tất cả để tránh hiển thị sai
            hideSearchResults()
        }
    }
    
    private fun openSearchResultsActivity() {
        if (phoneNumber.isEmpty()) return
        
        val intent = Intent(requireContext(), ContactSearchResultsActivity::class.java).apply {
            putExtra(ContactSearchResultsActivity.EXTRA_SEARCH_QUERY, phoneNumber)
        }
        startActivity(intent)
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
    }
    
    /**
     * Rung điện thoại khi vượt quá giới hạn số điện thoại
     */
    private fun vibratePhone() {
        try {
            val vibrator = requireContext().getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(100, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(100)
            }
        } catch (e: Exception) {
            Log.e("KeypadFragment", "Error vibrating phone", e)
        }
    }
    
    /**
     * Lưu số điện thoại vào ViewModel để khôi phục khi quay lại fragment
     */
    private fun savePhoneNumberToViewModel() {
        try {
            val keypadViewModel = ViewModelProvider(this).get(KeypadViewModel::class.java)
            keypadViewModel.setPhoneNumber(phoneNumber)
        } catch (e: Exception) {
            Log.e("KeypadFragment", "Error saving phone number to ViewModel", e)
        }
    }
    
    /**
     * Khôi phục số điện thoại từ ViewModel
     */
    private fun restorePhoneNumberFromViewModel(keypadViewModel: KeypadViewModel) {
        try {
            val savedPhoneNumber = keypadViewModel.getPhoneNumber()
            if (savedPhoneNumber.isNotEmpty()) {
                phoneNumber = savedPhoneNumber
                updatePhoneNumberDisplay()
                performContactSearch()
            } else {
                // Đảm bảo nút Add Contact được ẩn nếu không có số điện thoại
                updateAddContactButtonVisibility()
            }
        } catch (e: Exception) {
            Log.e("KeypadFragment", "Error restoring phone number from ViewModel", e)
        }
    }
    
    /**
     * Bắt đầu xóa liên tục khi giữ nút xóa
     */
    private fun startContinuousDelete() {
        // Đảm bảo dừng bất kỳ quá trình xóa nào đang chạy trước đó
        stopContinuousDelete()
        
        isDeletePressed = true
        deleteHandler = Handler(Looper.getMainLooper())
        
        deleteRunnable = object : Runnable {
            override fun run() {
                if (isDeletePressed && phoneNumber.isNotEmpty()) {
                    deleteLastDigit()
                    deleteHandler?.postDelayed(this, DELETE_REPEAT_DELAY_MS)
                } else {
                    // Tự động dừng nếu không còn số để xóa hoặc không còn được nhấn
                    stopContinuousDelete()
                }
            }
        }
        
        // Bắt đầu xóa sau một khoảng delay ngắn
        deleteHandler?.postDelayed(deleteRunnable!!, DELETE_DELAY_MS)
    }
    
    /**
     * Dừng xóa liên tục
     */
    private fun stopContinuousDelete() {
        isDeletePressed = false
        deleteRunnable?.let { runnable ->
            deleteHandler?.removeCallbacks(runnable)
        }
        deleteHandler = null
        deleteRunnable = null
    }
    
    /**
     * Cập nhật hiển thị nút Add Contact dựa trên việc có số điện thoại hay không
     */
    private fun updateAddContactButtonVisibility() {
        if (phoneNumber.isNotEmpty()) {
            binding.btnAddContact.visibility = View.VISIBLE
        } else {
            binding.btnAddContact.visibility = View.GONE
        }
    }
    
    // Responsive sizing được xử lý hoàn toàn bằng XML và dimens
    // Không cần code dynamic sizing trong Kotlin
    
    /**
     * Setup system window insets handling to adjust root layout padding
     * based on system bars and navigation
     */
    private fun setupSystemWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            
            // Convert 16dp to pixels for minimum padding
            val density = resources.displayMetrics.density
            val minimumPaddingPx = (16 * density).toInt()
            
            // Apply padding to root layout to handle system bars
            view.setPadding(
                view.paddingLeft,
                view.paddingTop,
                view.paddingRight,
                insets.bottom + minimumPaddingPx
            )
            
            Log.d("KeypadFragment", "Applied system window insets - bottom: ${insets.bottom}px, minimum padding: ${minimumPaddingPx}px, total bottom padding: ${insets.bottom + minimumPaddingPx}px")
            
            windowInsets
        }
    }
    
    
    /**
     * Cập nhật màu icon "more results" theo dark mode
     */
    private fun updateMoreResultsIconColor() {
        try {
            val nightModeFlags = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            val isDarkMode = nightModeFlags == Configuration.UI_MODE_NIGHT_YES
            
            if (isDarkMode) {
                // Dark mode: icon màu trắng
                binding.imgMoreResultsIcon.setColorFilter(
                    android.graphics.Color.WHITE,
                    android.graphics.PorterDuff.Mode.SRC_IN
                )
            } else {
                // Light mode: xóa color filter để dùng màu mặc định
                binding.imgMoreResultsIcon.clearColorFilter()
            }
            
            Log.d("KeypadFragment", "Updated more results icon color - dark mode: $isDarkMode")
        } catch (e: Exception) {
            Log.e("KeypadFragment", "Error updating more results icon color", e)
        }
    }
    
    // Guideline positioning được xử lý hoàn toàn bằng XML
    // Không cần code dynamic positioning trong Kotlin
    
    
    companion object {
        private const val REQUEST_PERMISSIONS = 1001
        private const val REQUEST_CALL_PERMISSION = 1002
    }
}
