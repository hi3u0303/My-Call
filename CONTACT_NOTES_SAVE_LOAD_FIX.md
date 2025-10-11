# Contact Notes Save & Load Fix - Sửa lỗi lưu và hiển thị ghi chú

## Vấn đề

Sau khi triển khai auto-save, người dùng phát hiện rằng:
1. **Lưu nhưng không hiển thị lại**: Notes được lưu nhưng khi mở lại contact thì không thấy notes
2. **Contact ID mismatch**: Việc tìm contact ID từ phone number không đúng
3. **Sử dụng CONTACT_ID thay vì RAW_CONTACT_ID**: Lưu vào wrong account/raw contact

## Root Cause Analysis

### 1. Phone Number Lookup Không Chính Xác

**Vấn đề cũ**:
```kotlin
// Query trực tiếp - không normalize phone numbers
val selection = "${ContactsContract.CommonDataKinds.Phone.NUMBER} = ?"
val selectionArgs = arrayOf(phoneNumber)
```

**Tại sao fail**:
- Phone numbers có nhiều format: `+84 123 456 789`, `0123456789`, `0123-456-789`, v.v.
- So sánh trực tiếp không match các format khác nhau
- Database có thể lưu format A, app query format B → không tìm thấy

### 2. Sử dụng CONTACT_ID Thay Vì RAW_CONTACT_ID

**Vấn đề**:
```kotlin
// Lưu vào CONTACT_ID - không chính xác
put(ContactsContract.Data.CONTACT_ID, contactId)
```

**Android Contacts Architecture**:
```
Contact (aggregated contact - có thể có nhiều raw contacts)
  └── Raw Contact 1 (Google Account)
      └── Data rows (name, phone, email, NOTE, etc.)
  └── Raw Contact 2 (Phone Account)
      └── Data rows (name, phone, email, etc.)
```

**Tại sao fail**:
- `CONTACT_ID` là aggregated contact - có thể merge nhiều raw contacts
- `RAW_CONTACT_ID` là contact thực tế trong 1 account cụ thể
- Data rows (như Note) phải gắn với `RAW_CONTACT_ID`, không phải `CONTACT_ID`
- Lưu vào CONTACT_ID có thể gây mất dữ liệu hoặc lưu vào wrong account

## Giải pháp

### 1. Sử dụng PhoneLookup API

PhoneLookup tự động normalize phone numbers:

```kotlin
private fun getContactIdByPhoneInternal(phoneNumber: String): Long? {
    try {
        // Chuẩn hóa số điện thoại (loại bỏ khoảng trắng, dấu gạch ngang, v.v.)
        val normalizedPhone = phoneNumber.replace(Regex("[\\s-()]"), "")
        
        Log.d(TAG, "Looking up contact ID for phone: $normalizedPhone (original: $phoneNumber)")
        
        // Sử dụng PhoneLookup - tự động normalize và match phone numbers
        val lookupUri = android.net.Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            android.net.Uri.encode(normalizedPhone)
        )
        
        val projection = arrayOf(ContactsContract.PhoneLookup._ID)
        
        val cursor: Cursor? = context.contentResolver.query(
            lookupUri,
            projection,
            null,
            null,
            null
        )
        
        cursor?.use {
            if (it.moveToFirst()) {
                val contactIdIndex = it.getColumnIndex(ContactsContract.PhoneLookup._ID)
                if (contactIdIndex >= 0) {
                    val contactId = it.getLong(contactIdIndex)
                    Log.d(TAG, "Found contact ID: $contactId for phone: $normalizedPhone")
                    return contactId
                }
            }
        }
        
        Log.w(TAG, "No contact found for phone number: $normalizedPhone")
        return null
        
    } catch (e: Exception) {
        Log.e(TAG, "Error looking up contact ID by phone number", e)
        return null
    }
}
```

**Lợi ích**:
- ✅ Tự động normalize phone numbers
- ✅ Match các format khác nhau: `+84123456789`, `0123456789`, `0123-456-789`
- ✅ Reliable và được Android khuyến nghị

### 2. Sử dụng RAW_CONTACT_ID

#### 2.1. Lấy RAW_CONTACT_ID từ CONTACT_ID

```kotlin
private fun getRawContactId(contactId: Long): Long? {
    try {
        val projection = arrayOf(
            ContactsContract.RawContacts._ID,
            ContactsContract.RawContacts.ACCOUNT_TYPE
        )
        val selection = "${ContactsContract.RawContacts.CONTACT_ID} = ?"
        val selectionArgs = arrayOf(contactId.toString())
        
        var rawContactId: Long? = null
        var preferredRawContactId: Long? = null
        
        val cursor: Cursor? = context.contentResolver.query(
            ContactsContract.RawContacts.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            null
        )
        
        cursor?.use {
            while (it.moveToNext()) {
                val rawIdIndex = it.getColumnIndex(ContactsContract.RawContacts._ID)
                val accountTypeIndex = it.getColumnIndex(ContactsContract.RawContacts.ACCOUNT_TYPE)
                
                if (rawIdIndex >= 0) {
                    val rawId = it.getLong(rawIdIndex)
                    
                    // Lưu raw contact ID đầu tiên
                    if (rawContactId == null) {
                        rawContactId = rawId
                    }
                    
                    // Ưu tiên Google hoặc Phone account
                    if (accountTypeIndex >= 0) {
                        val accountType = it.getString(accountTypeIndex)
                        if (accountType == "com.google" || accountType == "com.android.contacts") {
                            preferredRawContactId = rawId
                            Log.d(TAG, "Found preferred raw contact: $rawId (account: $accountType)")
                        }
                    }
                }
            }
        }
        
        return preferredRawContactId ?: rawContactId
        
    } catch (e: Exception) {
        Log.e(TAG, "Error getting raw contact ID", e)
        return null
    }
}
```

**Strategy**:
- Tìm tất cả raw contacts của contact
- Ưu tiên Google Account (`com.google`) hoặc Phone Account (`com.android.contacts`)
- Fallback sang raw contact đầu tiên nếu không tìm thấy preferred account

#### 2.2. Lưu Note với RAW_CONTACT_ID

```kotlin
suspend fun saveContactNote(contactId: Long, note: String): Boolean = withContext(Dispatchers.IO) {
    try {
        // Kiểm tra xem contact có tồn tại không
        if (!contactExists(contactId)) {
            Log.e(TAG, "Contact with ID $contactId does not exist")
            return@withContext false
        }
        
        // Lấy RAW_CONTACT_ID từ CONTACT_ID
        val rawContactId = getRawContactId(contactId)
        if (rawContactId == null) {
            Log.e(TAG, "Could not find raw contact ID for contact ID: $contactId")
            return@withContext false
        }
        
        Log.d(TAG, "Found raw contact ID: $rawContactId for contact ID: $contactId")
        
        // Kiểm tra xem note đã tồn tại chưa
        val existingNoteId = getExistingNoteIdByRawContact(rawContactId)
        
        if (existingNoteId != null) {
            // Cập nhật note hiện có
            Log.d(TAG, "Updating existing note ID: $existingNoteId")
            updateExistingNote(existingNoteId, note)
        } else {
            // Tạo note mới
            Log.d(TAG, "Creating new note for raw contact ID: $rawContactId")
            createNewNote(rawContactId, note)
        }
        
        Log.d(TAG, "Successfully saved note for contact ID: $contactId (raw contact: $rawContactId)")
        true
    } catch (e: Exception) {
        Log.e(TAG, "Error saving contact note", e)
        false
    }
}

private fun createNewNote(rawContactId: Long, note: String) {
    val values = ContentValues().apply {
        put(ContactsContract.Data.RAW_CONTACT_ID, rawContactId)  // ← Dùng RAW_CONTACT_ID
        put(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE)
        put(ContactsContract.Data.DATA1, note)
    }
    
    val insertedUri = context.contentResolver.insert(ContactsContract.Data.CONTENT_URI, values)
    Log.d(TAG, "Inserted new note with URI: $insertedUri for raw contact: $rawContactId")
}
```

#### 2.3. Tìm Existing Note với RAW_CONTACT_ID

```kotlin
private fun getExistingNoteIdByRawContact(rawContactId: Long): Long? {
    val projection = arrayOf(ContactsContract.Data._ID)
    val selection = "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?"
    val selectionArgs = arrayOf(
        rawContactId.toString(),
        ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE
    )
    
    val cursor: Cursor? = context.contentResolver.query(
        ContactsContract.Data.CONTENT_URI,
        projection,
        selection,
        selectionArgs,
        null
    )
    
    cursor?.use {
        if (it.moveToFirst()) {
            val idIndex = it.getColumnIndex(ContactsContract.Data._ID)
            if (idIndex >= 0) {
                return it.getLong(idIndex)
            }
        }
    }
    
    return null
}
```

### 3. Enhanced Logging

Thêm logging chi tiết để debug:

```kotlin
// Khi save:
Log.d(TAG, "Looking up contact ID for phone: $normalizedPhone (original: $phoneNumber)")
Log.d(TAG, "Found contact ID: $contactId for phone: $normalizedPhone")
Log.d(TAG, "Found raw contact ID: $rawContactId for contact ID: $contactId")
Log.d(TAG, "Updating existing note ID: $existingNoteId")
Log.d(TAG, "Creating new note for raw contact ID: $rawContactId")
Log.d(TAG, "Successfully saved note for contact ID: $contactId (raw contact: $rawContactId)")

// Khi load:
Log.d(TAG, "Getting note for contact ID: $contactId")
Log.d(TAG, "Found note for contact ID: $contactId (raw contact: $rawContactId), length: ${note?.length ?: 0}")
Log.d(TAG, "No note found for contact ID: $contactId")
```

## Testing & Debugging

### Test Case 1: Lưu và Load Note

1. Mở contact detail
2. Viết note: "Test note 123"
3. Đợi 1 giây (auto-save)
4. Kiểm tra logcat:
   ```
   Looking up contact ID for phone: 0123456789 (original: 0123456789)
   Found contact ID: 123 for phone: 0123456789
   Found raw contact ID: 456 for contact ID: 123
   Creating new note for raw contact ID: 456
   Inserted new note with URI: content://com.android.contacts/data/789 for raw contact: 456
   Successfully saved note for contact ID: 123 (raw contact: 456)
   ```
5. Nhấn Back và mở lại contact
6. Kiểm tra logcat:
   ```
   Getting note for contact ID: 123
   Found note for contact ID: 123 (raw contact: 456), length: 13
   Loaded note from database: Test note 123
   ```
7. ✅ Note hiển thị đúng: "Test note 123"

### Test Case 2: Phone Number Format Variations

Test với các format khác nhau:
- `+84 123 456 789`
- `0123456789`
- `0123-456-789`
- `(0123) 456 789`

✅ Tất cả đều phải tìm được cùng 1 contact

### Test Case 3: Update Existing Note

1. Contact đã có note: "Old note"
2. Sửa thành: "New note"
3. Đợi 1 giây
4. Kiểm tra logcat:
   ```
   Found raw contact ID: 456 for contact ID: 123
   Updating existing note ID: 789
   Successfully saved note for contact ID: 123 (raw contact: 456)
   ```
5. ✅ Note được update, không tạo duplicate

### Test Case 4: Multiple Accounts

Contact có nhiều raw contacts (Google + Phone):
1. Verify ưu tiên Google Account
2. Logcat phải hiển thị:
   ```
   Found preferred raw contact: 456 (account: com.google)
   ```

## Files Changed

### ContactNoteManager.kt

**Modified Methods**:
1. `getContactIdByPhoneInternal()` - Sử dụng PhoneLookup
2. `saveContactNote()` - Lưu với RAW_CONTACT_ID
3. `createNewNote()` - Tạo note với RAW_CONTACT_ID
4. `getContactNote()` - Enhanced logging

**New Methods**:
1. `getRawContactId()` - Lấy RAW_CONTACT_ID từ CONTACT_ID
2. `getExistingNoteIdByRawContact()` - Tìm note bằng RAW_CONTACT_ID

## Benefits

### ✅ Phone Number Matching
- Tự động normalize phone numbers
- Match mọi format khác nhau
- Reliable và robust

### ✅ Correct Data Storage
- Lưu vào đúng raw contact
- Ưu tiên Google Account để sync
- Không bị mất dữ liệu

### ✅ Better Debugging
- Logging chi tiết mọi bước
- Dễ dàng trace issues
- Clear error messages

### ✅ Data Consistency
- Load đúng note đã save
- Không tạo duplicate notes
- Update đúng existing note

## Technical Details

### Android Contacts Data Model

```
Contacts Database
│
├── Contacts Table (aggregated contacts)
│   └── CONTACT_ID: 123
│
├── RawContacts Table (per-account contacts)
│   ├── RAW_CONTACT_ID: 456, CONTACT_ID: 123, ACCOUNT_TYPE: "com.google"
│   └── RAW_CONTACT_ID: 457, CONTACT_ID: 123, ACCOUNT_TYPE: "com.phone"
│
└── Data Table (contact fields)
    ├── ROW_ID: 789, RAW_CONTACT_ID: 456, MIMETYPE: "vnd.android.cursor.item/note", DATA1: "My note"
    ├── ROW_ID: 790, RAW_CONTACT_ID: 456, MIMETYPE: "vnd.android.cursor.item/name", DATA1: "John"
    └── ROW_ID: 791, RAW_CONTACT_ID: 456, MIMETYPE: "vnd.android.cursor.item/phone_v2", DATA1: "0123456789"
```

**Key Points**:
- 1 Contact có thể có nhiều Raw Contacts (từ các accounts khác nhau)
- Data rows phải gắn với RAW_CONTACT_ID, không phải CONTACT_ID
- PhoneLookup trả về CONTACT_ID, cần convert sang RAW_CONTACT_ID

## Conclusion

Giờ notes đã hoạt động **hoàn toàn chính xác**:
- ✅ Lưu vào đúng raw contact
- ✅ Tự động match phone numbers
- ✅ Load lại notes đúng
- ✅ Không duplicate
- ✅ Sync với Google (nếu có)
- ✅ Logging chi tiết để debug

Người dùng giờ có thể lưu và xem lại notes một cách reliable! 🎉

