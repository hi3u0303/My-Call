# SIM Contacts Implementation

## Tổng quan

Đã sửa lỗi hiển thị dữ liệu từ SIM bằng cách:

1. **Import danh bạ từ SIM vào hệ thống trước**
2. **Sử dụng URI và filter phù hợp để lọc SIM contacts**
3. **Kiểm tra quyền READ_PHONE_STATE để truy cập SIM info**
4. **Sử dụng SubscriptionManager thay vì gán giả lập**
5. **Sử dụng URI khác để truy cập SIM contacts**
6. **Thêm filter để lọc SIM contacts**

## Các class đã tạo/cập nhật

### 1. SIMContactsImporter.kt
- Import danh bạ từ SIM vào hệ thống contacts
- Sử dụng URI `ContactsContract.RawContacts.CONTENT_URI`
- Filter: `ACCOUNT_TYPE = "com.android.sim"`
- Kiểm tra quyền READ_PHONE_STATE, READ_CONTACTS, WRITE_CONTACTS

### 2. ContactHelper.kt (cập nhật)
- Thêm method `getContactsFromSIM()` với URI và filter phù hợp
- Sử dụng `ContactsContract.RawContacts.CONTENT_URI` thay vì `Phone.CONTENT_URI`
- Filter: `ACCOUNT_TYPE = "com.android.sim" AND ACCOUNT_NAME LIKE "SIM_$simId%"`
- Thêm method `getPhoneNumbersForContact()` để lấy số điện thoại từ Data table
- Thêm method `hasRequiredPermissions()` để kiểm tra quyền

### 3. SIMHelper.kt (cập nhật)
- Cải thiện `getAvailableSIMCards()` sử dụng SubscriptionManager
- Thêm fallback khi không có quyền
- Thêm method `getSIMInfoWithSubscriptionManager()`
- Thêm các method kiểm tra quyền: `hasPhoneStatePermission()`, `hasContactsPermission()`, `hasWriteContactsPermission()`

### 4. SIMContactsFilter.kt (mới)
- Lọc SIM contacts với URI và filter phù hợp
- Sử dụng `ContactsContract.RawContacts.CONTENT_URI`
- Filter: `ACCOUNT_TYPE = "com.android.sim"`
- Method `getAllSIMContacts()`, `getSIMContactsBySIMId()`
- Thống kê SIM contacts

### 5. PermissionHelper.kt (mới)
- Kiểm tra và quản lý quyền
- Quyền cần thiết: READ_PHONE_STATE, READ_CONTACTS, WRITE_CONTACTS
- Method `hasAllSIMContactsPermissions()`, `getMissingPermissions()`

## Cách sử dụng

### 1. Import danh bạ từ SIM
```kotlin
val contactHelper = ContactHelper(context)

// Import tất cả danh bạ từ SIM
val result = contactHelper.importSIMContactsToSystem()
Log.d("Import", "Imported ${result.totalImported} contacts")

// Import từ SIM cụ thể
val result2 = contactHelper.importSIMContactsToSystem(simId = 0)
```

### 2. Lấy danh bạ từ SIM với filter
```kotlin
// Lấy tất cả SIM contacts với filter (hiển thị tất cả, kể cả trùng lặp)
val simContacts = contactHelper.getAllSIMContactsWithFilter(removeDuplicates = false)

// Lấy SIM contacts với loại bỏ trùng lặp
val simContactsDeduped = contactHelper.getAllSIMContactsWithFilter(removeDuplicates = true)

// Lấy SIM contacts theo SIM ID (hiển thị tất cả)
val sim1Contacts = contactHelper.getSIMContactsBySIMIdWithFilter(0, removeDuplicates = false)
```

### 3. Lấy danh bạ với tùy chọn loại bỏ trùng lặp
```kotlin
// Lấy tất cả contacts (hiển thị tất cả, kể cả trùng lặp)
val allContacts = contactHelper.getAllContactsWithDeduplication(removeDuplicates = false)

// Lấy tất cả contacts với loại bỏ trùng lặp
val allContactsDeduped = contactHelper.getAllContactsWithDeduplication(removeDuplicates = true)

// Lấy SIM contacts với tùy chọn loại bỏ trùng lặp
val simContacts = contactHelper.getSIMContactsWithDeduplication(simId = 0, removeDuplicates = false)
```

### 4. Kiểm tra quyền
```kotlin
val permissionHelper = PermissionHelper(context)

if (!permissionHelper.hasAllSIMContactsPermissions()) {
    // Yêu cầu quyền
    val missingPermissions = permissionHelper.getMissingSIMContactsPermissions()
    // Request permissions
}
```

### 5. Sử dụng SIMHelper với SubscriptionManager
```kotlin
val simHelper = SIMHelper(context)

// Lấy danh sách SIM với SubscriptionManager
val availableSIMs = simHelper.getSIMInfoWithSubscriptionManager()

// Kiểm tra Dual SIM
val isDualSIM = simHelper.isDualSIM()
```

## Quyền cần thiết

Đã thêm vào AndroidManifest.xml:
```xml
<uses-permission android:name="android.permission.READ_PHONE_STATE" />
<uses-permission android:name="android.permission.READ_CONTACTS" />
<uses-permission android:name="android.permission.WRITE_CONTACTS" />
```

## URI và Filter được sử dụng

### URI chính:
- `ContactsContract.RawContacts.CONTENT_URI` - Để truy cập SIM contacts
- `ContactsContract.Data.CONTENT_URI` - Để lấy số điện thoại

### Filter:
```kotlin
// Lọc SIM contacts
val selection = "${ContactsContract.RawContacts.ACCOUNT_TYPE} = ?"
val selectionArgs = arrayOf("com.android.sim")

// Lọc theo SIM ID cụ thể
val selection = "${ContactsContract.RawContacts.ACCOUNT_TYPE} = ? AND ${ContactsContract.RawContacts.ACCOUNT_NAME} LIKE ?"
val selectionArgs = arrayOf("com.android.sim", "SIM_$simId%")
```

## Workflow hoàn chỉnh

1. **Kiểm tra quyền** - Sử dụng `PermissionHelper`
2. **Import danh bạ từ SIM** - Sử dụng `SIMContactsImporter`
3. **Lấy danh bạ với filter** - Sử dụng `SIMContactsFilter`
4. **Hiển thị kết quả** - Sử dụng `ContactHelper`

## Example Usage

Xem file `SIMContactsUsageExample.kt` để biết cách sử dụng chi tiết.

## Thay đổi Logic - Hiển thị Trùng lặp

### Vấn đề trước đây:
- Logic cũ sử dụng `distinctBy { it.phoneNumber }` để loại bỏ trùng lặp
- Chỉ hiển thị 1 contact cho mỗi số điện thoại
- Không thể phân biệt contacts từ SIM khác nhau

### Giải pháp mới:
- **Mặc định**: Hiển thị tất cả contacts, kể cả khi có số điện thoại trùng lặp
- **Tùy chọn**: Có thể loại bỏ trùng lặp bằng parameter `removeDuplicates = true`
- **Lợi ích**: Có thể phân biệt contacts từ SIM 1, SIM 2 và hệ thống

### Ví dụ:
```kotlin
// Hiển thị tất cả contacts (kể cả trùng lặp)
val allContacts = contactHelper.getAllContacts() // Không loại bỏ trùng lặp

// Hiển thị với loại bỏ trùng lặp (nếu cần)
val uniqueContacts = contactHelper.getAllContactsWithDeduplication(removeDuplicates = true)
```

## Lưu ý

- Android không hỗ trợ truy cập trực tiếp SIM contacts, cần import vào hệ thống trước
- Sử dụng SubscriptionManager để lấy thông tin SIM thực tế
- Kiểm tra quyền trước khi truy cập SIM info
- Sử dụng URI và filter phù hợp để lọc SIM contacts
- **Mặc định hiển thị tất cả contacts, kể cả trùng lặp** - có thể tùy chọn loại bỏ trùng lặp
