package com.example.mycall.examples

import android.content.Context
import android.widget.ImageView
import com.example.mycall.data.contact.Contact
import com.example.mycall.utils.AvatarHelper
import android.util.Log

/**
 * Example class minh họa cách sử dụng AvatarHelper
 */
class AvatarUsageExample(private val context: Context) {
    
    private val avatarHelper = AvatarHelper(context)
    
    companion object {
        private const val TAG = "AvatarUsageExample"
    }
    
    /**
     * Example: Thiết lập avatar cho contact
     */
    fun setupContactAvatarExample(imageView: ImageView, contact: Contact) {
        Log.d(TAG, "=== Setup Contact Avatar Example ===")
        Log.d(TAG, "Contact: ${contact.displayName}")
        Log.d(TAG, "Phone: ${contact.phoneNumber}")
        Log.d(TAG, "Photo URI: ${contact.photoUri}")
        
        // Sử dụng AvatarHelper để thiết lập avatar
        avatarHelper.setupAvatar(imageView, contact)
        
        Log.d(TAG, "Avatar setup completed")
    }
    
    /**
     * Example: Thiết lập avatar với tên và ảnh
     */
    fun setupAvatarWithNameAndPhotoExample(imageView: ImageView, name: String?, photoUri: String?) {
        Log.d(TAG, "=== Setup Avatar with Name and Photo Example ===")
        Log.d(TAG, "Name: $name")
        Log.d(TAG, "Photo URI: $photoUri")
        
        // Sử dụng AvatarHelper để thiết lập avatar
        avatarHelper.setupAvatar(imageView, name, photoUri)
        
        Log.d(TAG, "Avatar setup completed")
    }
    
    /**
     * Example: Tạo avatar với kích thước tùy chỉnh
     */
    fun createCustomSizeAvatarExample() {
        Log.d(TAG, "=== Create Custom Size Avatar Example ===")
        
        // Tạo avatar với kích thước 64dp
        val avatar64dp = avatarHelper.createCustomSizeAvatar("AB", 64)
        Log.d(TAG, "Created 64dp avatar: ${avatar64dp.width}x${avatar64dp.height}")
        
        // Tạo avatar với kích thước 32dp
        val avatar32dp = avatarHelper.createCustomSizeAvatar("CD", 32)
        Log.d(TAG, "Created 32dp avatar: ${avatar32dp.width}x${avatar32dp.height}")
        
        // Tạo avatar với kích thước 128dp
        val avatar128dp = avatarHelper.createCustomSizeAvatar("EF", 128)
        Log.d(TAG, "Created 128dp avatar: ${avatar128dp.width}x${avatar128dp.height}")
    }
    
    /**
     * Example: Test với các tên khác nhau
     */
    fun testDifferentNamesExample() {
        Log.d(TAG, "=== Test Different Names Example ===")
        
        val testNames = listOf(
            "Nguyễn Văn A",
            "Trần Thị B",
            "Lê Văn C",
            "Phạm Thị D",
            "Hoàng Văn E",
            "Vũ Thị F",
            "Đặng Văn G",
            "Bùi Thị H",
            "Phan Văn I",
            "Ngô Thị J"
        )
        
        testNames.forEach { name ->
            val initials = Contact.getInitials(name)
            Log.d(TAG, "Name: $name -> Initials: $initials")
        }
    }
    
    /**
     * Example: Test với các trường hợp đặc biệt
     */
    fun testSpecialCasesExample() {
        Log.d(TAG, "=== Test Special Cases Example ===")
        
        val specialCases = listOf(
            "", // Tên rỗng
            "A", // 1 ký tự
            "A B", // 2 từ
            "A B C", // 3 từ
            "A B C D E", // Nhiều từ
            "Nguyễn-Văn-A", // Có dấu gạch ngang
            "A.B.C", // Có dấu chấm
            "A'B'C", // Có dấu nháy đơn
            "A\"B\"C", // Có dấu nháy kép
            "   A   B   ", // Có khoảng trắng thừa
            "123", // Số
            "!@#$%", // Ký tự đặc biệt
            "A@B#C\$D", // Nhiều ký tự đặc biệt
            "Test123", // Chữ và số
            "User.Name", // Dấu chấm
            "User/Name", // Dấu gạch chéo
            "User(Name)", // Dấu ngoặc
            "User\$Name", // Dấu dollar
            "User%Name", // Dấu phần trăm
            "User^Name", // Dấu mũ
            "User&Name", // Dấu và
            "User*Name", // Dấu sao
            "中文", // Tiếng Trung
            "한국어", // Tiếng Hàn
            "日本語" // Tiếng Nhật
        )
        
        specialCases.forEach { name ->
            val initials = Contact.getInitials(name)
            Log.d(TAG, "Name: '$name' -> Initials: '$initials'")
        }
    }
    
    /**
     * Example: Test logic lọc ký tự đặc biệt
     */
    fun testCharacterFilteringExample() {
        Log.d(TAG, "=== Test Character Filtering Example ===")
        
        val testCases = listOf(
            Pair("John.Doe", "JD"),
            Pair("Mary-Jane", "MJ"), 
            Pair("Bob@Smith", "BS"),
            Pair("Alice#123", "A1"),
            Pair("Tom\$Wilson", "TW"),
            Pair("Jane%Brown", "JB"),
            Pair("Mike^Davis", "MD"),
            Pair("Lisa&Jones", "LJ"),
            Pair("Dave*Miller", "DM"),
            Pair("Test.User", "TU"),
            Pair("User/Name", "UN"),
            Pair("Name(Test)", "NT"),
            Pair("User\$Name", "UN"),
            Pair("Name%Test", "NT"),
            Pair("Test^Name", "TN"),
            Pair("Name&User", "NU"),
            Pair("User*Test", "UT"),
            Pair("!@#\$%", "?"),
            Pair("A.B.C.D", "AD"),
            Pair("Test123", "T1"),
            Pair("User123Name", "UN"),
            Pair("中文名字", "?"),
            Pair("한국이름", "?"),
            Pair("日本語名前", "?")
        )
        
        testCases.forEach { (input, expected) ->
            val result = Contact.getInitials(input)
            val status = if (result == expected) "✓" else "✗"
            Log.d(TAG, "$status Input: '$input' -> Expected: '$expected', Got: '$result'")
        }
    }
    
    /**
     * Example: Workflow hoàn chỉnh
     */
    fun completeWorkflowExample(imageView: ImageView) {
        Log.d(TAG, "=== Complete Workflow Example ===")
        
        // 1. Test với contact có ảnh
        val contactWithPhoto = Contact(
            id = 1,
            displayName = "Nguyễn Văn A",
            phoneNumber = "0123456789",
            simId = 0,
            simName = "SIM 1",
            photoUri = "content://com.android.contacts/contacts/1/photo"
        )
        
        Log.d(TAG, "Step 1: Testing contact with photo")
        avatarHelper.setupAvatar(imageView, contactWithPhoto)
        
        // 2. Test với contact không có ảnh
        val contactWithoutPhoto = Contact(
            id = 2,
            displayName = "Trần Thị B",
            phoneNumber = "0987654321",
            simId = 1,
            simName = "SIM 2",
            photoUri = null
        )
        
        Log.d(TAG, "Step 2: Testing contact without photo")
        avatarHelper.setupAvatar(imageView, contactWithoutPhoto)
        
        // 3. Test với contact không có tên
        val contactWithoutName = Contact(
            id = 3,
            displayName = "",
            phoneNumber = "0555666777",
            simId = 0,
            simName = "SIM 1",
            photoUri = null
        )
        
        Log.d(TAG, "Step 3: Testing contact without name")
        avatarHelper.setupAvatar(imageView, contactWithoutName)
        
        Log.d(TAG, "Workflow completed successfully!")
    }
}
