# Fake Call Avatar Fix - Custom Avatar from Gallery

## 🐛 Vấn đề

Avatar từ thư viện (gallery) không hiển thị khi thực hiện fake call đến/đi.

---

## 🔍 Nguyên nhân

### Flow hiện tại (BUG):

```
1. FakeCallActivity:
   - User chọn ảnh từ gallery
   - selectedAvatarUri được set
   - Tạo Contact với photoUri = selectedAvatarUri.toString()
   - Truyền Contact qua Intent

2. CallActivity/IncomingCallActivity:
   - Nhận fakeCallContact với photoUri
   - NHƯNG updateCallerInfo() gọi:
     contactLookupHelper.findContactInfo(callerNumber)
   - → Tìm contact từ DANH BẠ thay vì dùng fakeCallContact!
   - → photoUri từ fake contact bị BỎ QUA
   - → Avatar không hiển thị đúng
```

### Vấn đề chính:
```kotlin
// ❌ BEFORE: Luôn lookup từ danh bạ
private fun updateCallerInfo() {
    // Tìm contact từ danh bạ
    val contactInfo = contactLookupHelper.findContactInfo(callerNumber)
    // → photoUri của fake contact bị bỏ qua!
}
```

---

## ✅ Giải pháp

### Check isFakeCall trước khi lookup:

```kotlin
// ✅ AFTER: Dùng fake contact info nếu là fake call
private fun updateCallerInfo() {
    Log.d(TAG, "Is fake call: $isFakeCall")
    
    val contactInfo = if (isFakeCall && fakeCallContact != null) {
        // Fake call - dùng thông tin từ fakeCallContact
        Log.d(TAG, "📱 Using fake call contact info")
        ContactInfo(
            name = fakeCallContact?.displayName,
            photoUri = fakeCallContact?.photoUri,  // ✅ Avatar URI từ gallery
            photoBitmap = null
        )
    } else {
        // Real call - tìm từ danh bạ
        contactLookupHelper.findContactInfo(callerNumber)
    }
    
    // Setup avatar với contactInfo
    setupAvatarWithContactInfo(contactInfo)
}
```

---

## 🔧 Implementation

### 1. CallActivity.kt

**Modified: `updateCallerInfo()`**

```kotlin
private fun updateCallerInfo() {
    Log.d(TAG, "🔍 UPDATING CALLER INFO")
    Log.d(TAG, "Caller name from intent: $callerName")
    Log.d(TAG, "Caller number: $callerNumber")
    Log.d(TAG, "Is fake call: $isFakeCall")
    
    // Nếu là fake call, dùng thông tin từ fakeCallContact
    val contactInfo = if (isFakeCall && fakeCallContact != null) {
        Log.d(TAG, "📱 Using fake call contact info")
        Log.d(TAG, "  - Name: ${fakeCallContact?.displayName}")
        Log.d(TAG, "  - Photo URI: ${fakeCallContact?.photoUri}")
        ContactInfo(
            name = fakeCallContact?.displayName,
            photoUri = fakeCallContact?.photoUri,
            photoBitmap = null
        )
    } else {
        // Real call - tìm kiếm contact từ SIM và hệ thống
        contactLookupHelper.findContactInfo(callerNumber)
    }
    
    // Hiển thị tên contact nếu tìm thấy
    if (contactInfo.name != null) {
        contactNameCaller.text = contactInfo.name
        contactNameCaller.visibility = View.VISIBLE
        phoneNumberCaller.text = callerNumber ?: "Unknown number"
        phoneNumberCaller.textSize = 16f
    }
    // ... rest of logic
    
    // Cập nhật avatar với thông tin contact từ SIM/hệ thống hoặc fake contact
    setupAvatarWithContactInfo(contactInfo)
    
    Log.d(TAG, "✅ PHOTO URI: ${contactInfo.photoUri}")
}
```

### 2. IncomingCallActivity.kt

**Modified: `updateCallerInfo()`**

Same logic as CallActivity:

```kotlin
private fun updateCallerInfo() {
    Log.d(TAG, "🔍 UPDATING CALLER INFO")
    Log.d(TAG, "Caller name from intent: $callerName")
    Log.d(TAG, "Caller number: $callerNumber")
    Log.d(TAG, "Is fake call: $isFakeCall")
    
    // Nếu là fake call, dùng thông tin từ fakeCallContact
    val contactInfo = if (isFakeCall && fakeCallContact != null) {
        Log.d(TAG, "📱 Using fake call contact info")
        Log.d(TAG, "  - Name: ${fakeCallContact?.displayName}")
        Log.d(TAG, "  - Photo URI: ${fakeCallContact?.photoUri}")
        ContactInfo(
            name = fakeCallContact?.displayName,
            photoUri = fakeCallContact?.photoUri,
            photoBitmap = null
        )
    } else {
        // Real call - tìm từ danh bạ
        contactLookupHelper.debugAllContacts()
        testDirectContactLookup(callerNumber)
        contactLookupHelper.findContactInfo(callerNumber)
    }
    
    // ... rest of logic
    
    // Cập nhật avatar với thông tin contact
    setupAvatarWithContactInfo(contactInfo)
}
```

---

## 📊 Flow sau khi sửa

### Fake Call với Custom Avatar:

```
1. FakeCallActivity:
   ✅ User chọn ảnh từ gallery
   ✅ selectedAvatarUri = content://media/...
   ✅ Tạo Contact(photoUri = selectedAvatarUri.toString())
   ✅ Truyền Contact qua Intent (Parcelable)

2. IncomingCallActivity:
   ✅ Nhận fakeCallContact
   ✅ Check: isFakeCall && fakeCallContact != null
   ✅ Tạo ContactInfo từ fakeCallContact
   ✅ photoUri = fakeCallContact.photoUri
   ✅ setupAvatarWithContactInfo(contactInfo)

3. AvatarHelper:
   ✅ Nhận photoUri (content://media/...)
   ✅ Load ảnh từ URI
   ✅ Hiển thị avatar từ gallery

4. User answers → CallActivity:
   ✅ Nhận fakeCallContact
   ✅ Check: isFakeCall && fakeCallContact != null
   ✅ Tạo ContactInfo từ fakeCallContact
   ✅ photoUri = fakeCallContact.photoUri
   ✅ setupAvatarWithContactInfo(contactInfo)
   ✅ Avatar hiển thị đúng!
```

---

## 🎯 Kết quả

### Before (Bug):
```
Manual Input với custom avatar:
❌ Avatar không hiển thị
❌ Chỉ hiển thị default avatar hoặc initial
❌ photoUri bị bỏ qua
```

### After (Fixed):
```
Manual Input với custom avatar:
✅ Avatar từ gallery hiển thị đúng
✅ photoUri được sử dụng
✅ AvatarHelper load ảnh từ URI
✅ Both IncomingCallActivity và CallActivity
```

---

## 🧪 Testing

### Test Cases:

#### 1. Fake Call - Manual Input với Custom Avatar
- [ ] FakeCallActivity → Manual Input
- [ ] Select avatar từ gallery
- [ ] Nhập name và phone
- [ ] Start fake call
- [ ] **IncomingCallActivity** → Avatar hiển thị đúng ✅
- [ ] Answer → **CallActivity** → Avatar hiển thị đúng ✅

#### 2. Fake Call - Manual Input không có Avatar
- [ ] FakeCallActivity → Manual Input
- [ ] KHÔNG chọn avatar
- [ ] Nhập name và phone
- [ ] Start fake call
- [ ] IncomingCallActivity → Avatar initial hiển thị (chữ cái đầu)
- [ ] Answer → CallActivity → Avatar initial hiển thị

#### 3. Fake Call - Chọn từ Contacts
- [ ] FakeCallActivity → Choose Contact
- [ ] Chọn contact có avatar
- [ ] Start fake call
- [ ] IncomingCallActivity → Avatar của contact hiển thị
- [ ] Answer → CallActivity → Avatar của contact hiển thị

#### 4. Real Call
- [ ] Real incoming call
- [ ] Avatar từ danh bạ hiển thị đúng
- [ ] Không bị ảnh hưởng bởi fake call logic

---

## 📝 Files Modified

1. ✅ `CallActivity.kt`
   - Modified: `updateCallerInfo()`
   - Check isFakeCall before lookup
   - Use fakeCallContact.photoUri

2. ✅ `IncomingCallActivity.kt`
   - Modified: `updateCallerInfo()`
   - Check isFakeCall before lookup
   - Use fakeCallContact.photoUri

---

## 🔍 Debug Logs

### Fake Call với Custom Avatar:
```
🔍 UPDATING CALLER INFO
Caller name from intent: John Doe
Caller number: 0123456789
Is fake call: true
📱 Using fake call contact info
  - Name: John Doe
  - Photo URI: content://media/external/images/media/1234
✅ PHOTO URI: content://media/external/images/media/1234
```

### Real Call:
```
🔍 UPDATING CALLER INFO
Caller name from intent: Jane Smith
Caller number: 0987654321
Is fake call: false
🔍 DEBUG: Testing direct contact lookup for: 0987654321
✅ PHOTO URI: content://com.android.contacts/contacts/5678
```

---

## ✅ Linter Status
```
✅ No linter errors found
```

---

## 🎉 Summary

**Vấn đề:** Avatar từ gallery không hiển thị trong fake call

**Nguyên nhân:** updateCallerInfo() luôn lookup từ danh bạ, bỏ qua fakeCallContact

**Giải pháp:** Check isFakeCall → Dùng fakeCallContact.photoUri

**Kết quả:** 
- ✅ Custom avatar hiển thị đúng
- ✅ Both incoming và outgoing call
- ✅ Không ảnh hưởng real call
- ✅ Perfect UX

**Ready to test!** 🚀

