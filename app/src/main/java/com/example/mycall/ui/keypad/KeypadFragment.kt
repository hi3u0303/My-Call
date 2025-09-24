package com.example.mycall.ui.keypad

import android.Manifest
import android.content.Intent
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
import android.widget.Toast
import android.os.Vibrator
import android.os.VibrationEffect
import android.content.Context
import android.content.res.Configuration
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.mycall.R
import com.example.mycall.data.sim.SIMAccount
import com.example.mycall.data.sim.SIMHelper
import com.example.mycall.data.contact.ContactSearchHelper
import com.example.mycall.data.contact.ContactSearchResult
import com.example.mycall.call.CallOutgoingManager
import com.example.mycall.databinding.FragmentKeypadBinding
import com.example.mycall.ui.contact.AddContactActivity
import com.example.mycall.ui.search.ContactSearchResultsActivity
import com.example.mycall.ui.permission.PermissionHelper

class KeypadFragment : Fragment() {

    private var _binding: FragmentKeypadBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var phoneNumberTextView: TextView
    private lateinit var simHelper: SIMHelper
    private lateinit var callOutgoingManager: CallOutgoingManager
    private lateinit var contactSearchHelper: ContactSearchHelper
    private var phoneNumber = ""
    private var availableSIMs = listOf<SIMAccount>()
    private var searchResults = listOf<ContactSearchResult>()
    
    // Constants
    private val MAX_PHONE_DIGITS = 13
    private val DELETE_DELAY_MS = 100L // Thời gian delay khi giữ nút xóa
    private val DELETE_REPEAT_DELAY_MS = 50L // Thời gian delay giữa các lần xóa liên tục
    
    // Delete button handling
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
        
        // Khôi phục số điện thoại từ ViewModel nếu có
        restorePhoneNumberFromViewModel(keypadViewModel)
        
        // Apply responsive sizing based on screen size
        applyResponsiveSizing()
        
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
            Toast.makeText(context, "Cần quyền gọi điện để thực hiện cuộc gọi", Toast.LENGTH_SHORT).show()
            PermissionHelper.requestRequiredPermissions(requireActivity(), REQUEST_CALL_PERMISSION)
            return
        }

        try {
            Log.d("KeypadFragment", "Creating call intent for: $phoneNumber")
            
            // Sử dụng hệ thống gọi điện - CallService sẽ tự động xử lý
            val callIntent = Intent(Intent.ACTION_CALL).apply {
                data = Uri.parse("tel:$phoneNumber")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            
            Log.d("KeypadFragment", "Starting call intent")
            startActivity(callIntent)
            
            Log.d("KeypadFragment", "Call intent started successfully")
        } catch (e: Exception) {
            Log.e("KeypadFragment", "Error making call", e)
            Toast.makeText(context, "Không thể thực hiện cuộc gọi: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupKeypadButtons() {
        val keypadButtons = listOf(
            binding.btn1 to "1",
            binding.btn2 to "2", 
            binding.btn3 to "3",
            binding.btn4 to "4",
            binding.btn5 to "5",
            binding.btn6 to "6",
            binding.btn7 to "7",
            binding.btn8 to "8",
            binding.btn9 to "9",
            binding.btnStar to "*",
            binding.btn0 to "0",
            binding.btnHash to "#"
        )

        keypadButtons.forEach { (frameLayout, digit) ->
            frameLayout.setOnClickListener {
                addDigit(digit)
            }
        }
    }

    private fun setupActionButtons() {
        binding.btnCall.setOnClickListener {
            if (phoneNumber.isNotEmpty()) {
                if (simHelper.isDualSIM()) {
                    showSIMSelectionDialog()
                } else {
                    makeCall(phoneNumber, simHelper.getDefaultSIMForCall())
                }
            }
        }

        // Cải thiện nút xóa với chức năng giữ để xóa nhanh
        binding.btnDelete.setOnClickListener {
            deleteLastDigit()
        }
        
        // Xử lý giữ nút xóa để xóa liên tục
        binding.btnDelete.setOnLongClickListener {
            startContinuousDelete()
            true
        }
        
        // Add Contact button
        binding.btnAddContact.setOnClickListener {
            openAddContactActivity()
        }
    }
    
    private fun setupSearchResultViews() {
        // Click listener cho contact search result - thực hiện cuộc gọi
        binding.layoutContactSearchResult.setOnClickListener {
            if (searchResults.isNotEmpty()) {
                val firstResult = searchResults.first()
                makeCallToContact(firstResult.phoneNumber)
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
        
        phoneNumber += digit
        updatePhoneNumberDisplay()
        performContactSearch()
        
        // Lưu số điện thoại vào ViewModel
        savePhoneNumberToViewModel()
    }

    private fun deleteLastDigit() {
        if (phoneNumber.isNotEmpty()) {
            phoneNumber = phoneNumber.dropLast(1)
            updatePhoneNumberDisplay()
            performContactSearch()
            
            // Lưu số điện thoại vào ViewModel
            savePhoneNumberToViewModel()
        }
    }

    private fun updatePhoneNumberDisplay() {
        phoneNumberTextView.text = phoneNumber
    }
    
    private fun showSIMSelectionDialog() {
        val dialog = SIMSelectionDialog(availableSIMs) { selectedSIM ->
            makeCall(phoneNumber, selectedSIM)
        }
        dialog.show(parentFragmentManager, "sim_selection")
    }

    private fun makeCall(phoneNumber: String, simAccount: SIMAccount) {
        // Kiểm tra có thể thực hiện cuộc gọi không
        if (!callOutgoingManager.canMakeCall()) {
            val error = callOutgoingManager.getCallError()
            Toast.makeText(context, error ?: "Không thể thực hiện cuộc gọi", Toast.LENGTH_LONG).show()
            return
        }
        
        // Thực hiện cuộc gọi đi
        val success = callOutgoingManager.makeOutgoingCall(
            phoneNumber = phoneNumber,
            callerDisplayName = null,
            simAccount = simAccount
        )
        
        if (!success) {
            Toast.makeText(context, "Không thể thực hiện cuộc gọi", Toast.LENGTH_SHORT).show()
        }
    }
    
    /**
     * Thực hiện cuộc gọi đến số liên lạc được chọn
     */
    private fun makeCallToContact(contactPhoneNumber: String) {
        Log.d("KeypadFragment", "Making call to contact: $contactPhoneNumber")
        
        // Kiểm tra quyền CALL_PHONE
        if (!checkCallPermission()) {
            Toast.makeText(context, "Cần quyền gọi điện để thực hiện cuộc gọi", Toast.LENGTH_SHORT).show()
            requestCallPermission()
            return
        }
        
        // Kiểm tra có thể thực hiện cuộc gọi không
        if (!callOutgoingManager.canMakeCall()) {
            val error = callOutgoingManager.getCallError()
            Toast.makeText(context, error ?: "Không thể thực hiện cuộc gọi", Toast.LENGTH_LONG).show()
            return
        }
        
        // Chọn SIM để gọi
        if (simHelper.isDualSIM()) {
            // Hiển thị dialog chọn SIM cho cuộc gọi liên lạc
            val dialog = SIMSelectionDialog(availableSIMs) { selectedSIM ->
                performCallToContact(contactPhoneNumber, selectedSIM)
            }
            dialog.show(parentFragmentManager, "sim_selection_contact")
        } else {
            // Gọi trực tiếp với SIM mặc định
            performCallToContact(contactPhoneNumber, simHelper.getDefaultSIMForCall())
        }
    }
    
    /**
     * Thực hiện cuộc gọi đến liên lạc với SIM đã chọn
     */
    private fun performCallToContact(contactPhoneNumber: String, simAccount: SIMAccount) {
        try {
            Log.d("KeypadFragment", "Performing call to contact: $contactPhoneNumber with SIM: ${simAccount.displayName}")
            
            val success = callOutgoingManager.makeOutgoingCall(
                phoneNumber = contactPhoneNumber,
                callerDisplayName = null,
                simAccount = simAccount
            )
            
            if (success) {
                Log.d("KeypadFragment", "Call to contact initiated successfully")
                // Cập nhật số điện thoại hiện tại thành số của liên lạc
                phoneNumber = contactPhoneNumber
                updatePhoneNumberDisplay()
            } else {
                Toast.makeText(context, "Không thể thực hiện cuộc gọi", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Log.e("KeypadFragment", "Error making call to contact", e)
            Toast.makeText(context, "Lỗi khi thực hiện cuộc gọi: ${e.message}", Toast.LENGTH_SHORT).show()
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
                    Toast.makeText(context, "Cần quyền truy cập thông tin SIM", Toast.LENGTH_LONG).show()
                }
            }
            REQUEST_CALL_PERMISSION -> {
                if (PermissionHelper.isPermissionGranted(grantResults)) {
                    Toast.makeText(context, "Đã cấp quyền gọi điện!", Toast.LENGTH_SHORT).show()
                    // Thử gọi lại nếu có số điện thoại từ intent
                    if (phoneNumber.isNotEmpty()) {
                        makeCallFromIntent(phoneNumber)
                    }
                } else {
                    Toast.makeText(context, "Cần quyền gọi điện để thực hiện cuộc gọi", Toast.LENGTH_LONG).show()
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
        val intent = Intent(requireContext(), AddContactActivity::class.java)
        // Truyền số điện thoại hiện tại nếu có
        val numberToPass = phoneNumber ?: this.phoneNumber
        if (numberToPass.isNotEmpty()) {
            intent.putExtra(AddContactActivity.EXTRA_PHONE_NUMBER, numberToPass)
        }
        startActivityForResult(intent, REQUEST_ADD_CONTACT)
    }
    
    private fun performContactSearch() {
        if (phoneNumber.isEmpty()) {
            hideSearchResults()
            return
        }
        
        try {
            searchResults = contactSearchHelper.searchContacts(phoneNumber)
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
        
        // Hiển thị kết quả đầu tiên
        val firstResult = searchResults.first()
        binding.textContactName.text = firstResult.displayName
        
        // Làm đậm phần số điện thoại đang nhập
        val highlightedNumber = highlightPhoneNumber(firstResult.phoneNumber, phoneNumber)
        binding.textContactNumber.text = highlightedNumber
        
        // Hiển thị layout kết quả tìm kiếm
        binding.layoutContactSearchResult.visibility = View.VISIBLE
        
        // Hiển thị "X more" nếu có nhiều hơn 1 kết quả
        if (searchResults.size > 1) {
            val moreCount = searchResults.size - 1
            binding.textMoreResults.text = "$moreCount more..."
            binding.layoutMoreResults.visibility = View.VISIBLE
        } else {
            binding.layoutMoreResults.visibility = View.GONE
        }
    }
    
    /**
     * Đổi màu phần số điện thoại trùng khớp với số đang nhập thành màu đen
     */
    private fun highlightPhoneNumber(fullNumber: String, searchQuery: String): CharSequence {
        if (searchQuery.isEmpty()) return fullNumber
        
        val spannableString = android.text.SpannableString(fullNumber)
        val searchQueryLower = searchQuery.lowercase()
        val fullNumberLower = fullNumber.lowercase()
        
        // Tìm vị trí của search query trong số điện thoại
        val startIndex = fullNumberLower.indexOf(searchQueryLower)
        if (startIndex != -1) {
            val endIndex = startIndex + searchQuery.length
            spannableString.setSpan(
                android.text.style.ForegroundColorSpan(android.graphics.Color.BLACK),
                startIndex,
                endIndex,
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        
        return spannableString
    }
    
    private fun hideSearchResults() {
        binding.layoutContactSearchResult.visibility = View.GONE
        binding.layoutMoreResults.visibility = View.GONE
        searchResults = emptyList()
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
        if (requestCode == REQUEST_ADD_CONTACT && resultCode == android.app.Activity.RESULT_OK) {
            val contactSaved = data?.getBooleanExtra(AddContactActivity.EXTRA_CONTACT_SAVED, false) ?: false
            if (contactSaved) {
                val contactName = data?.getStringExtra(AddContactActivity.EXTRA_CONTACT_NAME) ?: ""
                Toast.makeText(context, "Đã lưu liên lạc: $contactName", Toast.LENGTH_SHORT).show()
            }
        }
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
            }
        } catch (e: Exception) {
            Log.e("KeypadFragment", "Error restoring phone number from ViewModel", e)
        }
    }
    
    /**
     * Bắt đầu xóa liên tục khi giữ nút xóa
     */
    private fun startContinuousDelete() {
        if (isDeletePressed) return
        
        isDeletePressed = true
        deleteHandler = Handler(Looper.getMainLooper())
        
        deleteRunnable = object : Runnable {
            override fun run() {
                if (isDeletePressed && phoneNumber.isNotEmpty()) {
                    deleteLastDigit()
                    deleteHandler?.postDelayed(this, DELETE_REPEAT_DELAY_MS)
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
        deleteRunnable?.let { deleteHandler?.removeCallbacks(it) }
        deleteHandler = null
        deleteRunnable = null
    }
    
    /**
     * Apply responsive sizing based on screen size and density
     */
    private fun applyResponsiveSizing() {
        val context = requireContext()
        val displayMetrics = DisplayMetrics()
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager.defaultDisplay.getMetrics(displayMetrics)
        
        val screenWidthDp = displayMetrics.widthPixels / displayMetrics.density
        val screenHeightDp = displayMetrics.heightPixels / displayMetrics.density
        val smallestWidthDp = minOf(screenWidthDp, screenHeightDp)
        
        Log.d("KeypadFragment", "Screen dimensions: ${displayMetrics.widthPixels}x${displayMetrics.heightPixels}")
        Log.d("KeypadFragment", "Screen density: ${displayMetrics.density}")
        Log.d("KeypadFragment", "Screen width DP: $screenWidthDp, height DP: $screenHeightDp")
        Log.d("KeypadFragment", "Smallest width DP: $smallestWidthDp")
        
        // Adjust keypad button sizes based on screen size
        adjustKeypadButtonSizes(smallestWidthDp, displayMetrics.density)
        
        // Adjust phone number text size based on screen width
        adjustPhoneNumberTextSize(screenWidthDp)
        
        // Adjust call button size based on screen size
        adjustCallButtonSize(smallestWidthDp)
    }
    
    /**
     * Adjust keypad button sizes based on screen size
     */
    private fun adjustKeypadButtonSizes(smallestWidthDp: Float, density: Float) {
        val keypadButtons = listOf(
            binding.btn1, binding.btn2, binding.btn3,
            binding.btn4, binding.btn5, binding.btn6,
            binding.btn7, binding.btn8, binding.btn9,
            binding.btnStar, binding.btn0, binding.btnHash
        )
        
        // Calculate dynamic button height based on screen size
        val baseButtonHeight = when {
            smallestWidthDp < 360 -> 60f // Small screens
            smallestWidthDp < 600 -> 80f // Normal screens
            else -> 100f // Large screens
        }
        
        val buttonHeightPx = (baseButtonHeight * density).toInt()
        
        keypadButtons.forEach { button ->
            val layoutParams = button.layoutParams
            layoutParams.height = buttonHeightPx
            button.layoutParams = layoutParams
        }
        
        Log.d("KeypadFragment", "Adjusted keypad button height to: ${buttonHeightPx}px ($baseButtonHeight dp)")
    }
    
    /**
     * Adjust phone number text size based on screen width
     */
    private fun adjustPhoneNumberTextSize(screenWidthDp: Float) {
        val baseTextSize = when {
            screenWidthDp < 360 -> 28f // Small screens
            screenWidthDp < 600 -> 36f // Normal screens
            else -> 48f // Large screens
        }
        
        phoneNumberTextView.textSize = baseTextSize
        Log.d("KeypadFragment", "Adjusted phone number text size to: ${baseTextSize}sp")
    }
    
    /**
     * Adjust call button size based on screen size
     */
    private fun adjustCallButtonSize(smallestWidthDp: Float) {
        val baseButtonSize = when {
            smallestWidthDp < 360 -> 60f // Small screens
            smallestWidthDp < 600 -> 72f // Normal screens
            else -> 88f // Large screens
        }
        
        val density = resources.displayMetrics.density
        val buttonSizePx = (baseButtonSize * density).toInt()
        
        val layoutParams = binding.btnCall.layoutParams
        layoutParams.width = buttonSizePx
        layoutParams.height = buttonSizePx
        binding.btnCall.layoutParams = layoutParams
        
        Log.d("KeypadFragment", "Adjusted call button size to: ${buttonSizePx}px ($baseButtonSize dp)")
    }
    
    companion object {
        private const val REQUEST_PERMISSIONS = 1001
        private const val REQUEST_CALL_PERMISSION = 1002
        private const val REQUEST_ADD_CONTACT = 1003
    }
}
