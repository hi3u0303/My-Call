package com.example.mycall.ui.contacts

import android.content.Context
import android.util.Log
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.R
import com.example.mycall.data.contact.Contact

/**
 * Helper class để xử lý logic alphabet scroll
 */
class AlphabetScrollHelper(
    private val context: Context,
    private val recyclerView: RecyclerView,
    private val alphabetScrollLayout: LinearLayout
) {
    
    private val alphabetLetters = listOf(
        "A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M",
        "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z", "#"
    )
    
    private var contactList = listOf<Contact>()
    private var adapter: androidx.recyclerview.widget.RecyclerView.Adapter<*>? = null
    private var currentHighlightedLetter: String? = null
    
    companion object {
        private const val TAG = "AlphabetScrollHelper"
    }
    
    /**
     * Khởi tạo alphabet scroll với danh sách contacts
     */
    fun initialize(contacts: List<Contact>, adapter: androidx.recyclerview.widget.RecyclerView.Adapter<*>) {
        this.contactList = contacts
        this.adapter = adapter
        setupAlphabetScroll()
        updateAlphabetVisibility()
    }
    
    /**
     * Cập nhật danh sách contacts và alphabet scroll
     */
    fun updateContacts(contacts: List<Contact>) {
        this.contactList = contacts
        updateAlphabetVisibility()
    }
    
    /**
     * Thiết lập alphabet scroll với click listeners
     */
    private fun setupAlphabetScroll() {
        // Xóa tất cả views cũ
        alphabetScrollLayout.removeAllViews()
        
        // Tạo TextView cho mỗi chữ cái
        alphabetLetters.forEach { letter ->
            val textView = TextView(context).apply {
                text = letter
                textSize = 10f
                setTextColor(context.getColor(android.R.color.darker_gray))
                setPadding(2, 2, 2, 2)
                isClickable = true
                isFocusable = true
                background = context.getDrawable(android.R.drawable.list_selector_background)
                
                // Click listener với hiệu ứng rung nhẹ
                setOnClickListener {
                    // Hiệu ứng rung nhẹ
                    animate().scaleX(0.9f).scaleY(0.9f).setDuration(100)
                        .withEndAction {
                            animate().scaleX(1.0f).scaleY(1.0f).setDuration(100).start()
                        }
                        .start()
                    
                    // Scroll đến chữ cái tương ứng
                    scrollToLetter(letter)
                }
            }
            
            alphabetScrollLayout.addView(textView)
        }
    }
    
    /**
     * Scroll đến chữ cái được chọn
     */
    private fun scrollToLetter(selectedLetter: String) {
        Log.d(TAG, "Scrolling to letter: $selectedLetter")
        
        val position = findFirstContactWithLetter(selectedLetter)
        if (position != -1) {
            // Scroll đến vị trí tìm được với offset để hiển thị rõ
            val layoutManager = recyclerView.layoutManager as? LinearLayoutManager
            layoutManager?.scrollToPositionWithOffset(position, 0)
            
            // Highlight chữ cái được chọn
            highlightLetter(selectedLetter)
            
            Log.d(TAG, "Scrolled to position: $position for letter: $selectedLetter")
        } else {
            Log.d(TAG, "No contacts found starting with letter: $selectedLetter")
            // Vẫn highlight chữ cái ngay cả khi không tìm thấy contact
            highlightLetter(selectedLetter)
        }
    }
    
    /**
     * Tìm vị trí contact đầu tiên bắt đầu bằng chữ cái được chọn
     */
    private fun findFirstContactWithLetter(letter: String): Int {
        return contactList.indexOfFirst { contact ->
            val firstChar = getFirstCharacter(contact.displayName)
            when (letter) {
                "#" -> {
                    // Ký tự đặc biệt, số, hoặc không phải chữ cái
                    !firstChar.matches(Regex("[A-Za-z]"))
                }
                else -> {
                    // Chữ cái chính xác (không phân biệt hoa thường)
                    firstChar.equals(letter, ignoreCase = true)
                }
            }
        }
    }
    
    /**
     * Lấy ký tự đầu tiên của tên contact
     */
    private fun getFirstCharacter(displayName: String): String {
        val trimmedName = displayName.trim()
        return if (trimmedName.isNotEmpty()) {
            trimmedName.first().toString()
        } else {
            ""
        }
    }
    
    /**
     * Highlight chữ cái được chọn
     */
    private fun highlightLetter(letter: String) {
        // Bỏ highlight chữ cái cũ
        currentHighlightedLetter?.let { oldLetter ->
            val oldIndex = alphabetLetters.indexOf(oldLetter)
            if (oldIndex != -1 && oldIndex < alphabetScrollLayout.childCount) {
                val oldTextView = alphabetScrollLayout.getChildAt(oldIndex) as? TextView
                oldTextView?.setTextColor(context.getColor(android.R.color.darker_gray))
                oldTextView?.setTypeface(null, android.graphics.Typeface.NORMAL)
            }
        }
        
        // Highlight chữ cái mới - chỉ đổi màu thành đen
        val newIndex = alphabetLetters.indexOf(letter)
        if (newIndex != -1 && newIndex < alphabetScrollLayout.childCount) {
            val newTextView = alphabetScrollLayout.getChildAt(newIndex) as? TextView
            newTextView?.setTextColor(context.getColor(android.R.color.black))
            newTextView?.setTypeface(null, android.graphics.Typeface.BOLD)
        }
        
        currentHighlightedLetter = letter
    }
    
    /**
     * Cập nhật hiển thị alphabet scroll - luôn hiển thị tất cả chữ cái
     */
    private fun updateAlphabetVisibility() {
        if (alphabetScrollLayout.childCount == 0) return
        
        // Luôn hiển thị tất cả chữ cái A-Z và #
        alphabetLetters.forEachIndexed { index, letter ->
            val textView = alphabetScrollLayout.getChildAt(index) as? TextView
            if (textView != null) {
                // Luôn hiển thị tất cả chữ cái
                textView.visibility = View.VISIBLE
                textView.alpha = 1.0f
            }
        }
    }
    
    /**
     * Cập nhật highlight dựa trên vị trí hiện tại của RecyclerView
     */
    fun updateHighlightBasedOnScroll() {
        val layoutManager = recyclerView.layoutManager as? LinearLayoutManager ?: return
        
        val firstVisiblePosition = layoutManager.findFirstVisibleItemPosition()
        if (firstVisiblePosition >= 0 && firstVisiblePosition < contactList.size) {
            val firstContact = contactList[firstVisiblePosition]
            val firstChar = getFirstCharacter(firstContact.displayName)
            
            // Tìm chữ cái tương ứng
            val correspondingLetter = when {
                firstChar.matches(Regex("[A-Za-z]")) -> firstChar.uppercase()
                else -> "#"
            }
            
            // Chỉ cập nhật highlight nếu khác với chữ cái hiện tại
            if (correspondingLetter != currentHighlightedLetter) {
                highlightLetter(correspondingLetter)
            }
        }
    }
    
    /**
     * Reset highlight
     */
    fun resetHighlight() {
        currentHighlightedLetter?.let { letter ->
            val index = alphabetLetters.indexOf(letter)
            if (index != -1 && index < alphabetScrollLayout.childCount) {
                val textView = alphabetScrollLayout.getChildAt(index) as? TextView
                textView?.setTextColor(context.getColor(android.R.color.darker_gray))
                textView?.setTypeface(null, android.graphics.Typeface.NORMAL)
            }
        }
        currentHighlightedLetter = null
    }
}
