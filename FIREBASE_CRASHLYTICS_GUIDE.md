# Firebase Crashlytics - Hướng dẫn sử dụng

## 📋 Tổng quan

Firebase Crashlytics đã được tích hợp hoàn chỉnh vào dự án MyCall để tự động thu thập và phân tích crash reports.

## ✅ Đã tích hợp

### 1. Dependencies
- ✅ Firebase Crashlytics Plugin (`3.0.2`)
- ✅ Firebase Crashlytics KTX library
- ✅ Mapping file upload cho release builds

### 2. Code Integration
- ✅ `AnalyticsHelper.kt` - Tất cả Crashlytics methods
- ✅ `MyCallApplication.kt` - Khởi tạo tự động
- ✅ Exception logging trong các activity quan trọng:
  - `BlockedNumbersActivity.kt`
  - `FakeCallManager.kt`

## 🚀 Cách sử dụng

### Tự động crash reporting
Crashlytics sẽ **tự động** catch và report mọi uncaught exception. Không cần code thêm!

### Log non-fatal exceptions
Trong các try-catch blocks:

```kotlin
try {
    // Risky operation
    callScreeningHelper.addBlockedNumber(phoneNumber)
} catch (e: Exception) {
    // Log to Crashlytics
    AnalyticsHelper.logException(e)
    AnalyticsHelper.logCrashMessage("Failed to add blocked number")
    
    // Show error to user
    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
}
```

### Add custom keys cho debugging
```kotlin
// Before potential crash point
AnalyticsHelper.setCustomKey("screen", "ContactDetail")
AnalyticsHelper.setCustomKey("contact_count", 150)
AnalyticsHelper.setCustomKey("has_sim", true)
```

### Log breadcrumbs
```kotlin
AnalyticsHelper.logCrashMessage("User clicked fake call button")
AnalyticsHelper.logCrashMessage("Starting fake call with countdown: 30s")
```

### Set user ID (anonymous only!)
```kotlin
// ❌ NEVER use personal info
// AnalyticsHelper.setCrashlyticsUserId(phoneNumber)

// ✅ Use anonymous ID
val anonymousId = "user_${UUID.randomUUID()}"
AnalyticsHelper.setCrashlyticsUserId(anonymousId)
```

## 🧪 Testing Crashlytics

### Method 1: Force crash from code

Thêm button test trong `SettingFragment.kt` (debug only):

```kotlin
// In setupClickListeners()
binding.btnTestCrash.setOnClickListener {
    if (BuildConfig.DEBUG) {
        soundManager.playKeyClickSound()
        AnalyticsHelper.forceTestCrash()
    }
}
```

### Method 2: Crash từ terminal
```bash
adb shell am start -a android.intent.action.VIEW \
    -d "mycall://crash-test" com.example.mycall
```

### Method 3: Manual exception
```kotlin
try {
    throw RuntimeException("Test Exception")
} catch (e: Exception) {
    AnalyticsHelper.logException(e)
}
```

## 📱 Xem Crash Reports

### Bước 1: Enable Crashlytics trong Firebase Console
1. Mở [Firebase Console](https://console.firebase.google.com/)
2. Chọn project **myCall**
3. Click **Crashlytics** trong menu bên trái
4. Click **Enable Crashlytics**

### Bước 2: Build và run app
```bash
# Debug build
./gradlew assembleDebug

# Install
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Bước 3: Trigger test crash
1. Mở app
2. Vào Settings
3. Click button "Test Crash" (nếu có)
4. App sẽ crash

### Bước 4: Restart app
1. Mở lại app
2. Crashlytics sẽ tự động upload crash report

### Bước 5: Xem reports
1. Đợi 5-10 phút
2. Refresh Firebase Console → Crashlytics
3. Xem crash report với full stack trace

## 📊 Dashboard Information

Trong Firebase Console, bạn sẽ thấy:

### Overview Tab
- 📈 **Crash-free users percentage**
- 🔥 **Crash velocity** (số crash/giờ)
- 📱 **Affected users count**

### Issues Tab
- 🐛 **Top crashes** sorted by impact
- 📊 **Stack traces** đầy đủ
- 🔍 **Custom keys** và breadcrumbs
- 📱 **Device information** (OS, model, RAM, etc.)
- 👤 **User sessions** affected

### Events Timeline
- ⏱️ Thời gian crash xảy ra
- 🔄 Số lần crash tương tự
- 📊 Distribution theo version/device

## 🔒 Privacy & Security

### ✅ Safe - Được log:
- Stack traces
- Device info (model, OS version, RAM)
- App version
- Custom keys (non-PII)
- Breadcrumb logs

### ❌ NEVER log:
- Phone numbers
- Contact names
- Email addresses
- Personal identifiable information (PII)
- User passwords/tokens

### Example:
```kotlin
// ❌ BAD - Don't do this!
AnalyticsHelper.setCustomKey("phone", phoneNumber)
AnalyticsHelper.setCrashlyticsUserId(userEmail)

// ✅ GOOD - Safe to log
AnalyticsHelper.setCustomKey("has_phone", true)
AnalyticsHelper.setCustomKey("sim_count", 2)
AnalyticsHelper.setCrashlyticsUserId("user_${hashedId}")
```

## 🔧 ProGuard Configuration

File `proguard-rules.pro` đã có rules cho Crashlytics:

```proguard
# Firebase Crashlytics
-keepattributes SourceFile,LineNumberTable
-keep public class * extends java.lang.Exception
-keep class com.google.firebase.crashlytics.** { *; }
-dontwarn com.google.firebase.crashlytics.**
```

## 📈 Best Practices

### 1. Log context trước potential crash
```kotlin
AnalyticsHelper.logCrashMessage("About to process ${contacts.size} contacts")
AnalyticsHelper.setCustomKey("contact_count", contacts.size)
// ... risky operation
```

### 2. Log exceptions trong catch blocks
```kotlin
try {
    // Operation
} catch (e: Exception) {
    AnalyticsHelper.logException(e)  // ← Always do this
    // Handle error
}
```

### 3. Add meaningful custom keys
```kotlin
AnalyticsHelper.setCustomKey("last_action", "make_call")
AnalyticsHelper.setCustomKey("sim_selected", selectedSIM.id.toString())
```

### 4. Don't spam breadcrumbs
```kotlin
// ❌ Too much - don't log every keystroke
editText.addTextChangedListener {
    AnalyticsHelper.logCrashMessage("Text changed: $it")  // BAD!
}

// ✅ Just right - log important actions
binding.btnSave.setOnClickListener {
    AnalyticsHelper.logCrashMessage("User clicked save contact")  // GOOD!
    saveContact()
}
```

## 🎯 Monitoring Strategy

### Critical paths to monitor:
1. ✅ **Fake Call** - Already added logging
2. ✅ **Blocking numbers** - Already added logging
3. **Call handling** - Consider adding
4. **Contact operations** - Consider adding
5. **Permission requests** - Consider adding

### Alerts (trong Firebase Console):
- Set up alerts for:
  - Crash-free users < 99%
  - New crash issues
  - Velocity threshold exceeded

## 🚨 Troubleshooting

### Crashlytics không xuất hiện trong Console?
1. Đảm bảo `google-services.json` đã đúng
2. Rebuild app: `./gradlew clean build`
3. Run app ít nhất 1 lần
4. Đợi 5-10 phút

### Crash reports không upload?
1. Check internet connection
2. Restart app sau crash
3. Check logs: `adb logcat | grep Crashlytics`

### Cannot resolve Crashlytics classes?
1. Sync Gradle: **File → Sync Project with Gradle Files**
2. Invalidate caches: **File → Invalidate Caches / Restart**
3. Clean build: `./gradlew clean`

## 📚 Resources

- [Firebase Crashlytics Docs](https://firebase.google.com/docs/crashlytics)
- [Android Setup Guide](https://firebase.google.com/docs/crashlytics/get-started?platform=android)
- [Customize Reports](https://firebase.google.com/docs/crashlytics/customize-crash-reports)

---

**✨ Crashlytics đã sẵn sàng! Build app và test ngay thôi! 🚀**

