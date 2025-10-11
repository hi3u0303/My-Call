# 🗑️ Triển Khai Chức Năng Xóa Contact

## 📋 Tổng Quan
Đã triển khai hoàn chỉnh chức năng xóa contact thực sự từ hệ thống Android khi long-press contact trong `ContactsFragment`.

## ✅ Những Gì Đã Làm

### 1. **ContactHelper.kt** - Thêm Methods Xóa Contact
📁 `app/src/main/java/com/example/mycall/data/contact/ContactHelper.kt`

**Thêm 3 methods mới:**

#### `deleteContact(contactId: Long): Boolean`
- Xóa contact khỏi hệ thống Android bằng Contact ID
- Sử dụng `ContactsContract.RawContacts.CONTENT_URI`
- Xử lý exceptions: `SecurityException`, `Exception`
- Return `true` nếu thành công, `false` nếu thất bại
- Log chi tiết cho debugging

#### `deleteContactByPhoneNumber(phoneNumber: String): Boolean`
- Xóa contact theo số điện thoại
- Tìm Contact ID từ phone number trước
- Gọi `deleteContact()` để thực hiện xóa

#### `getContactIdByPhoneNumber(phoneNumber: String): Long?`
- Private method để tìm Contact ID từ số điện thoại
- Query từ `ContactsContract.CommonDataKinds.Phone.CONTENT_URI`
- Return `null` nếu không tìm thấy

**Code mẫu:**
```kotlin
fun deleteContact(contactId: Long): Boolean {
    return try {
        val uri = ContactsContract.RawContacts.CONTENT_URI
        val selection = "${ContactsContract.RawContacts.CONTACT_ID} = ?"
        val selectionArgs = arrayOf(contactId.toString())
        
        val deletedRows = context.contentResolver.delete(uri, selection, selectionArgs)
        
        if (deletedRows > 0) {
            Log.d(TAG, "Successfully deleted contact ID: $contactId")
            true
        } else {
            Log.w(TAG, "No rows deleted for contact ID: $contactId")
            false
        }
    } catch (e: Exception) {
        Log.e(TAG, "Error deleting contact", e)
        false
    }
}
```

---

### 2. **AndroidManifest.xml** - Permission
📁 `app/src/main/AndroidManifest.xml`

**Trạng thái:** ✅ Permission `WRITE_CONTACTS` đã có sẵn (dòng 17)
```xml
<uses-permission android:name="android.permission.WRITE_CONTACTS" />
```

---

### 3. **ContactContextMenu.kt** - Logic Xóa Thực Với Dialog
📁 `app/src/main/java/com/example/mycall/ui/contacts/ContactContextMenu.kt`

**Thay đổi:**

#### a. Thêm Import
```kotlin
import com.example.mycall.data.contact.ContactHelper
```

#### b. Thêm Field
```kotlin
private lateinit var contactHelper: ContactHelper
```

#### c. Khởi Tạo trong `show()`
```kotlin
contactHelper = ContactHelper(context)
```

#### d. Update `deleteContact()` Method
**Trước:**
```kotlin
private fun deleteContact() {
    // TODO: Implement actual contact deletion
    Toast.makeText(context, "Đã xóa liên hệ: ${contact.displayName}", Toast.LENGTH_SHORT).show()
    onContactDeleted()
}
```

**Sau:**
```kotlin
private fun deleteContact() {
    // Kiểm tra permission
    if (!checkWriteContactsPermission()) {
        requestWriteContactsPermission()
        return
    }
    
    // Hiển thị dialog xác nhận
    if (context is androidx.fragment.app.FragmentActivity) {
        androidx.appcompat.app.AlertDialog.Builder(context)
            .setTitle("Xóa liên hệ")
            .setMessage("Bạn có chắc chắn muốn xóa ${contact.displayName} khỏi danh bạ?\n\nThao tác này không thể hoàn tác.")
            .setPositiveButton("Xóa") { dialog, _ ->
                performDeleteContact()
                dialog.dismiss()
            }
            .setNegativeButton("Hủy") { dialog, _ ->
                dialog.dismiss()
            }
            .setCancelable(true)
            .show()
    }
}
```

#### e. Thêm `performDeleteContact()` Method
```kotlin
private fun performDeleteContact() {
    // Thực hiện xóa trong background thread
    Thread {
        try {
            val success = contactHelper.deleteContact(contact.id)
            
            // Cập nhật UI trên main thread
            (context as? androidx.fragment.app.FragmentActivity)?.runOnUiThread {
                if (success) {
                    Toast.makeText(
                        context, 
                        "Đã xóa ${contact.displayName} khỏi danh bạ", 
                        Toast.LENGTH_SHORT
                    ).show()
                    onContactDeleted()
                } else {
                    Toast.makeText(
                        context, 
                        "Không thể xóa liên hệ. Vui lòng thử lại.", 
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        } catch (e: Exception) {
            Log.e("ContactContextMenu", "Error deleting contact", e)
            (context as? androidx.fragment.app.FragmentActivity)?.runOnUiThread {
                Toast.makeText(
                    context, 
                    "Lỗi khi xóa liên hệ: ${e.message}", 
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }.start()
}
```

#### f. Thêm Permission Check Methods
```kotlin
private fun checkWriteContactsPermission(): Boolean {
    return ActivityCompat.checkSelfPermission(
        context,
        Manifest.permission.WRITE_CONTACTS
    ) == PackageManager.PERMISSION_GRANTED
}

private fun requestWriteContactsPermission() {
    if (context is androidx.fragment.app.FragmentActivity) {
        ActivityCompat.requestPermissions(
            context as androidx.fragment.app.FragmentActivity,
            arrayOf(Manifest.permission.WRITE_CONTACTS),
            REQUEST_WRITE_CONTACTS_PERMISSION
        )
        Toast.makeText(context, "Cần quyền ghi danh bạ để xóa liên hệ", Toast.LENGTH_LONG).show()
    }
}
```

#### g. Update Companion Object
```kotlin
companion object {
    private const val REQUEST_CALL_PERMISSION = 1001
    private const val REQUEST_WRITE_CONTACTS_PERMISSION = 1004
}
```

---

### 4. **ContactsFragment.kt** - Xử Lý Permission Callback
📁 `app/src/main/java/com/example/mycall/ui/contacts/ContactsFragment.kt`

**Thay đổi:**

#### a. Thêm Constant
```kotlin
companion object {
    private const val REQUEST_PERMISSIONS = 1001
    private const val REQUEST_CONTACT_PERMISSIONS = 1002
    private const val REQUEST_CALL_PERMISSION = 1003
    private const val REQUEST_WRITE_CONTACTS_PERMISSION = 1004  // ← MỚI
    private const val REQUEST_CONTACT_DETAIL = 1005
}
```

#### b. Thêm Permission Callback trong `onRequestPermissionsResult()`
```kotlin
REQUEST_WRITE_CONTACTS_PERMISSION -> {
    if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
        Toast.makeText(context, "Đã cấp quyền ghi danh bạ", Toast.LENGTH_SHORT).show()
    } else {
        Toast.makeText(context, "Cần quyền ghi danh bạ để xóa liên hệ", Toast.LENGTH_LONG).show()
    }
}
```

---

## 🎯 Luồng Hoạt Động

### **User Flow:**
```
1. Long-press contact item
   ↓
2. Context menu hiển thị
   ↓
3. Click "Delete"
   ↓
4. Check WRITE_CONTACTS permission
   ├─ Có permission → Tiếp tục bước 5
   └─ Không có → Request permission → Dừng
   ↓
5. Hiển thị AlertDialog xác nhận
   ├─ Click "Xóa" → Tiếp tục bước 6
   └─ Click "Hủy" → Đóng dialog
   ↓
6. performDeleteContact() - Background thread
   ↓
7. contactHelper.deleteContact(contact.id)
   ├─ Success → Toast "Đã xóa" + onContactDeleted()
   └─ Fail → Toast "Không thể xóa"
   ↓
8. onContactDeleted() callback trong ContactsFragment
   ↓
9. Refresh contact cache và reload danh sách
```

### **Code Flow:**
```kotlin
// ContactContextMenu.kt
deleteContact()
  → checkWriteContactsPermission()
    → requestWriteContactsPermission() [nếu chưa có permission]
  → AlertDialog.Builder()
    → performDeleteContact()
      → contactHelper.deleteContact(contact.id) [background thread]
        → ContentResolver.delete()
      → onContactDeleted() [success callback]

// ContactsFragment.kt
showContextMenu()
  → ContactContextMenu(
      onContactDeleted = {
          contactCache.refreshCache()
          needsForceRefresh = true
          loadAllContacts()
      }
  )
```

---

## 🔒 Security & Safety

### **1. Permission Check**
- ✅ Kiểm tra `WRITE_CONTACTS` permission trước khi xóa
- ✅ Request permission nếu chưa có
- ✅ Hiển thị message rõ ràng khi cần permission

### **2. User Confirmation**
- ✅ Dialog xác nhận trước khi xóa
- ✅ Hiển thị tên contact cần xóa
- ✅ Cảnh báo "Thao tác này không thể hoàn tác"
- ✅ Cho phép cancel

### **3. Error Handling**
- ✅ Try-catch cho tất cả operations
- ✅ Log chi tiết lỗi
- ✅ Toast message thông báo lỗi cho user
- ✅ Xử lý `SecurityException` riêng

### **4. Thread Safety**
- ✅ Xóa contact trong background thread
- ✅ Update UI trên main thread (runOnUiThread)
- ✅ Không block UI

---

## 📊 Test Cases

### **Test Case 1: Xóa Contact Thành Công**
**Steps:**
1. Long-press một contact
2. Click "Delete" trong context menu
3. Click "Xóa" trong dialog xác nhận

**Expected:**
- Toast: "Đã xóa [Tên] khỏi danh bạ"
- Contact biến mất khỏi danh sách
- Danh sách contacts được refresh

### **Test Case 2: Không Có Permission**
**Steps:**
1. Revoke WRITE_CONTACTS permission
2. Long-press contact và click "Delete"

**Expected:**
- Request permission dialog hiển thị
- Toast: "Cần quyền ghi danh bạ để xóa liên hệ"
- Contact không bị xóa

### **Test Case 3: Cancel Delete**
**Steps:**
1. Long-press contact
2. Click "Delete"
3. Click "Hủy" trong dialog

**Expected:**
- Dialog đóng
- Contact không bị xóa
- Menu context đóng

### **Test Case 4: Xóa Thất Bại**
**Steps:**
1. Xóa system contact hoặc read-only contact

**Expected:**
- Toast: "Không thể xóa liên hệ. Vui lòng thử lại."
- Contact vẫn còn trong danh sách

---

## ⚠️ Lưu Ý Quan Trọng

### **1. Không Thể Hoàn Tác**
- ⚠️ Contact bị xóa VĨNH VIỄN khỏi hệ thống Android
- ⚠️ Không thể restore sau khi xóa
- ⚠️ Ảnh hưởng đến tất cả apps sử dụng contact này

### **2. System Contacts**
- ⚠️ Một số contacts có thể không xóa được (system contacts, read-only)
- ⚠️ SIM contacts có thể cần xử lý đặc biệt
- ⚠️ Synced contacts (Google, Exchange) có thể sync lại

### **3. Permission**
- ⚠️ WRITE_CONTACTS là dangerous permission
- ⚠️ User có thể từ chối permission
- ⚠️ Cần xử lý trường hợp permission bị revoke runtime

### **4. Performance**
- ✅ Xóa trong background thread - không block UI
- ✅ ContentResolver.delete() có thể chậm với contacts lớn
- ✅ Refresh danh sách sau khi xóa có thể mất vài giây

---

## 🎨 UI/UX Improvements

### **Dialog Design:**
```
┌─────────────────────────────────┐
│  Xóa liên hệ                    │
├─────────────────────────────────┤
│                                 │
│  Bạn có chắc chắn muốn xóa     │
│  [Tên Contact] khỏi danh bạ?   │
│                                 │
│  Thao tác này không thể hoàn    │
│  tác.                           │
│                                 │
├─────────────────────────────────┤
│           [Hủy]  [Xóa]          │
└─────────────────────────────────┘
```

### **Toast Messages:**
- ✅ Success: "Đã xóa [Tên] khỏi danh bạ" (SHORT)
- ⚠️ Fail: "Không thể xóa liên hệ. Vui lòng thử lại." (LONG)
- ❌ Error: "Lỗi khi xóa liên hệ: [Error message]" (LONG)
- ℹ️ Permission: "Cần quyền ghi danh bạ để xóa liên hệ" (LONG)

---

## 🔍 Debugging

### **Log Tags:**
- `ContactHelper`: Operations trong ContactHelper
- `ContactContextMenu`: Operations trong context menu

### **Log Messages:**
```kotlin
// Success
Log.d(TAG, "Successfully deleted contact ID: $contactId ($deletedRows rows)")

// Warning
Log.w(TAG, "No rows deleted for contact ID: $contactId")
Log.w(TAG, "Contact not found for phone number: $phoneNumber")

// Error
Log.e(TAG, "Permission denied for deleting contact", e)
Log.e(TAG, "Error deleting contact ID: $contactId", e)
Log.e("ContactContextMenu", "Error deleting contact", e)
```

---

## ✅ Checklist

- [x] Thêm methods xóa contact vào ContactHelper
- [x] Check permission WRITE_CONTACTS trong AndroidManifest
- [x] Update ContactContextMenu với logic xóa thực
- [x] Thêm dialog xác nhận trước khi xóa
- [x] Xử lý permission check và request
- [x] Background thread cho delete operation
- [x] Update ContactsFragment với permission callback
- [x] Error handling cho tất cả edge cases
- [x] Toast messages cho user feedback
- [x] Log messages cho debugging
- [x] Không có linter errors

---

## 🚀 Kết Quả

Chức năng xóa contact đã được triển khai hoàn chỉnh với:
- ✅ **Xóa thực sự** khỏi hệ thống Android (không còn là TODO)
- ✅ **Dialog xác nhận** để tránh xóa nhầm
- ✅ **Permission handling** đầy đủ
- ✅ **Error handling** robust
- ✅ **Thread safety** - không block UI
- ✅ **User feedback** rõ ràng qua Toast
- ✅ **Logging** chi tiết cho debugging

**Status:** ✅ HOÀN THÀNH & SẴN SÀNG SỬ DỤNG

