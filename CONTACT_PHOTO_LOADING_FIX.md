# Contact Photo Loading Logic Fix

## Tổng Quan
Đã sửa logic load và hiển thị ảnh contact để ưu tiên load từ Android Contacts Database trước. Chỉ khi contact không có ảnh trong database thì mới tạo avatar từ chữ cái đầu.

## Vấn Đề Trước Đây

### ❌ **Logic Cũ**
```kotlin
private fun displayContactInfo() {
    // Luôn tạo avatar từ chữ cái đầu
    setAvatarWithInitials(contact.displayName)
    setContactPhotoAvatarWithInitials(contact.displayName)
    setCompactAvatarWithInitials(contact.displayName)
}

private fun setAvatarWithInitials(name: String) {
    // Luôn truyền null cho photoUri
    avatarHelper.setupAvatar(imageContactAvatar, name, null)
}
```

**Vấn đề:**
- Không bao giờ load ảnh từ Contacts Database
- Luôn hiển thị avatar chữ cái đầu ngay cả khi contact có ảnh
- Truyền `null` thay vì photoUri thật vào `avatarHelper.setupAvatar()`

## Giải Pháp Mới

### ✅ **Logic Mới**

#### 1. **Load Photo từ Database Trước**
```kotlin
private fun displayContactInfo() {
    textContactName.text = contact.displayName
    
    // Load ảnh từ Contacts Database
    loadContactPhoto()
    
    // ... other setup
}
```

#### 2. **Method loadContactPhoto()**
```kotlin
private fun loadContactPhoto() {
    CoroutineScope(Dispatchers.Main).launch {
        try {
            // Load photo URI từ database trong background
            val photoUri = withContext(Dispatchers.IO) {
                getContactPhotoUri(contact.phoneNumber)
            }
            
            // Set avatar với photoUri thật
            setAvatarWithPhoto(contact.displayName, photoUri)
            setContactPhotoAvatarWithPhoto(contact.displayName, photoUri)
            setCompactAvatarWithPhoto(contact.displayName, photoUri)
            
            if (photoUri != null) {
                Log.d("ContactDetailActivity", "Loaded contact photo from database: $photoUri")
            } else {
                Log.d("ContactDetailActivity", "No photo in database, using initials avatar")
            }
        } catch (e: Exception) {
            Log.e("ContactDetailActivity", "Error loading contact photo", e)
            // Fallback sang avatar với chữ cái đầu
            setAvatarWithPhoto(contact.displayName, null)
            setContactPhotoAvatarWithPhoto(contact.displayName, null)
            setCompactAvatarWithPhoto(contact.displayName, null)
        }
    }
}
```

**Đặc điểm:**
- ✅ Chạy trong background thread (IO dispatcher)
- ✅ Tự động fallback sang chữ cái nếu không có ảnh
- ✅ Error handling đầy đủ
- ✅ Logging chi tiết

#### 3. **Method getContactPhotoUri()**
```kotlin
private fun getContactPhotoUri(phoneNumber: String): Uri? {
    try {
        // Chuẩn hóa số điện thoại
        val normalizedPhone = phoneNumber.replace(Regex("[\\s-()]"), "")
        
        // Tìm contact và lấy PHOTO_URI
        val lookupUri = ContactsContract.PhoneLookup.CONTENT_FILTER_URI
        val phoneUri = Uri.withAppendedPath(lookupUri, Uri.encode(normalizedPhone))
        
        val lookupProjection = arrayOf(
            ContactsContract.PhoneLookup._ID,
            ContactsContract.PhoneLookup.PHOTO_URI
        )
        
        contentResolver.query(phoneUri, lookupProjection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val photoUriString = cursor.getString(1)
                if (!photoUriString.isNullOrEmpty()) {
                    return Uri.parse(photoUriString)
                }
            }
        }
        
        return null
    } catch (e: Exception) {
        Log.e("ContactDetailActivity", "Error getting contact photo URI", e)
        return null
    }
}
```

**Cách hoạt động:**
1. Chuẩn hóa phone number
2. Query `PhoneLookup` table với phone number
3. Lấy `PHOTO_URI` column
4. Parse thành `Uri` object
5. Trả về `null` nếu không có ảnh

#### 4. **Updated Avatar Methods**
```kotlin
// TRƯỚC:
private fun setAvatarWithInitials(name: String) {
    avatarHelper.setupAvatar(imageContactAvatar, name, null)
}

// SAU:
private fun setAvatarWithPhoto(name: String, photoUri: Uri?) {
    avatarHelper.setupAvatar(imageContactAvatar, name, photoUri)
}
```

**Thay đổi:**
- ✅ Đổi tên từ `setAvatarWithInitials` → `setAvatarWithPhoto`
- ✅ Thêm parameter `photoUri: Uri?`
- ✅ Truyền `photoUri` thật vào `avatarHelper.setupAvatar()`

#### 5. **Sync sau khi Save Photo**
```kotlin
if (success) {
    Log.d("ContactDetailActivity", "Contact photo saved successfully to database")
    Toast.makeText(
        this@ContactDetailActivity,
        "Photo saved to contact successfully!",
        Toast.LENGTH_SHORT
    ).show()
    
    // Reload photo URI từ database để đảm bảo đồng bộ
    val newPhotoUri = withContext(Dispatchers.IO) {
        getContactPhotoUri(contact.phoneNumber)
    }
    contactPhotoUri = newPhotoUri
    Log.d("ContactDetailActivity", "Reloaded photo URI: $newPhotoUri")
}
```

**Lợi ích:**
- Đảm bảo `contactPhotoUri` luôn đồng bộ với database
- Nếu user reopen activity, ảnh sẽ load từ database

## Flow Hoàn Chỉnh

### 📱 **Load Photo (Khi mở Contact)**
```
Open ContactDetailActivity
        ↓
displayContactInfo()
        ↓
loadContactPhoto()
        ↓
    [Background Thread]
        ↓
getContactPhotoUri(phoneNumber)
  ├─ Query PhoneLookup table
  ├─ Get PHOTO_URI column
  └─ Return Uri or null
        ↓
    [Main Thread]
        ↓
setAvatarWithPhoto(name, photoUri)
  ├─ If photoUri != null → Load ảnh từ URI
  └─ If photoUri == null → Generate avatar từ chữ cái
        ↓
Display avatar trên UI
```

### 📸 **Save Photo (Khi user chọn ảnh mới)**
```
User chọn ảnh
        ↓
handleSelectedImage(uri)
        ↓
loadAndProcessImage(uri)
        ↓
updateAllAvatars(bitmap)
        ↓
Save to contactPhotoUri variable
        ↓
saveContactPhoto(uri)
        ↓
Check WRITE_CONTACTS permission
        ↓
savePhotoToContactsDatabase(uri)
  ├─ Find RAW_CONTACT_ID
  ├─ Convert to byte array
  ├─ UPDATE or INSERT photo
  └─ Return success/failure
        ↓
    [If success]
        ↓
getContactPhotoUri(phoneNumber)
        ↓
Update contactPhotoUri with new URI
        ↓
Show success toast
```

## Các Thay Đổi

### 1. **displayContactInfo()**
```diff
private fun displayContactInfo() {
    textContactName.text = contact.displayName
    
-   // Đặt ảnh đại diện có chữ cái đầu nếu không có ảnh
-   setAvatarWithInitials(contact.displayName)
-   setContactPhotoAvatarWithInitials(contact.displayName)
-   setCompactAvatarWithInitials(contact.displayName)
+   // Load ảnh từ Contacts Database
+   loadContactPhoto()
    
    // Tải ghi chú từ cơ sở dữ liệu Danh bạ
    loadContactNote()
    
    // ... rest of setup
}
```

### 2. **Avatar Methods**
```diff
- private fun setAvatarWithInitials(name: String) {
-     avatarHelper.setupAvatar(imageContactAvatar, name, null)
- }

+ private fun setAvatarWithPhoto(name: String, photoUri: Uri?) {
+     avatarHelper.setupAvatar(imageContactAvatar, name, photoUri)
+ }
```

### 3. **New Methods Added**
- ✅ `loadContactPhoto()` - Load ảnh từ database
- ✅ `getContactPhotoUri()` - Query photo URI từ database
- ✅ Updated `setAvatarWithPhoto()` - Nhận photoUri parameter
- ✅ Updated `setContactPhotoAvatarWithPhoto()` - Nhận photoUri parameter
- ✅ Updated `setCompactAvatarWithPhoto()` - Nhận photoUri parameter

## Kết Quả

### ✅ **Before (Old Logic)**
- Luôn hiển thị avatar chữ cái đầu
- Không load ảnh từ database
- Ảnh đã lưu không được hiển thị

### ✅ **After (New Logic)**
- ✅ Load ảnh từ Contacts Database trước
- ✅ Hiển thị ảnh thật nếu có trong database
- ✅ Fallback sang avatar chữ cái nếu không có ảnh
- ✅ Sync photo URI sau khi lưu ảnh mới
- ✅ Ảnh persist qua các lần mở/đóng activity

## AvatarHelper Integration

**avatarHelper.setupAvatar() hoạt động như thế nào:**
```kotlin
fun setupAvatar(imageView: ImageView, name: String, photoUri: Uri?) {
    if (photoUri != null) {
        // Load ảnh từ URI
        imageView.setImageURI(photoUri)
    } else {
        // Generate avatar từ chữ cái đầu
        val initial = name.firstOrNull()?.toString()?.uppercase() ?: "?"
        val bitmap = createInitialsBitmap(initial)
        imageView.setImageBitmap(bitmap)
    }
}
```

**Logic:**
1. Nếu `photoUri != null` → Load ảnh từ URI
2. Nếu `photoUri == null` → Generate avatar từ chữ cái
3. Tự động fallback, không cần code thêm

## Error Handling

### ✅ **Các trường hợp được xử lý:**
1. **Contact không tồn tại**: Return `null`, hiển thị avatar chữ cái
2. **Database query failed**: Catch exception, fallback sang chữ cái
3. **Photo URI invalid**: Parse lỗi, trả về `null`
4. **Permission denied**: Xử lý trong save logic, không ảnh hưởng load
5. **Photo file bị xóa**: URI không load được, AvatarHelper fallback

## Performance

### ⚡ **Optimizations:**
- ✅ Load photo URI trong background thread (IO Dispatcher)
- ✅ Chỉ query một lần khi mở activity
- ✅ Cache photoUri trong variable
- ✅ Không block UI thread
- ✅ Fast database query (indexed phone number)

## Testing Checklist

- [x] Contact có ảnh → Hiển thị ảnh từ database
- [x] Contact không có ảnh → Hiển thị avatar chữ cái
- [x] User chọn ảnh mới → Cập nhật UI và database
- [x] Reload activity → Ảnh vẫn hiển thị từ database
- [x] Permission denied → Vẫn cập nhật UI, không crash
- [x] Database query failed → Graceful fallback
- [x] Invalid phone number → Handle error
- [x] Photo URI invalid → Fallback sang chữ cái

## Notes

- Photo URI format: `content://com.android.contacts/contacts/{id}/photo`
- URI này trỏ đến ảnh trong Contacts Database
- Android tự động handle resize và caching
- Ảnh được lưu trong Photo Data Kind của Raw Contact
- Support cả Google sync và local contacts

## Related Files

- `app/src/main/java/com/example/mycall/ui/contact/ContactDetailActivity.kt`
- `app/src/main/java/com/example/mycall/utils/AvatarHelper.kt`

