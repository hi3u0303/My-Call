# Fix: USE_FULL_SCREEN_INTENT Permission và Battery Optimization

## Vấn đề

### 1. Thiếu quyền USE_FULL_SCREEN_INTENT
- Android 14+ yêu cầu quyền `USE_FULL_SCREEN_INTENT` để hiển thị full screen notification
- Không có quyền này, incoming call không hiển thị full screen trên màn hình khóa

### 2. Battery Optimization kill service
- Battery Optimization có thể kill CallBackgroundService khi app ở background
- Notification channel có thể bị người dùng tắt
- Dẫn đến không nhận được thông báo cuộc gọi

## Giải pháp

### 1. Thêm Permissions vào AndroidManifest.xml

```xml
<!-- Full screen intent permission for Android 14+ -->
<uses-permission android:name="android.permission.USE_FULL_SCREEN_INTENT" />

<!-- Request to ignore battery optimizations -->
<uses-permission android:name="android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" />
```

**Giải thích:**
- `USE_FULL_SCREEN_INTENT` - Cho phép hiển thị notification full screen (Android 14+)
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` - Cho phép request tắt battery optimization

### 2. Tạo NotificationHelper class

File: `app/src/main/java/com/example/mycall/utils/NotificationHelper.kt`

Class này cung cấp các methods để:

#### A. Kiểm tra Notification Channel
```kotlin
fun isNotificationChannelEnabled(context: Context, channelId: String): Boolean
```
- Kiểm tra xem notification channel có bị tắt không
- Return `false` nếu channel bị tắt hoặc importance = NONE

#### B. Kiểm tra Notifications
```kotlin
fun areNotificationsEnabled(context: Context): Boolean
```
- Kiểm tra xem notifications có được bật cho app không

#### C. Kiểm tra Battery Optimization
```kotlin
fun isBatteryOptimizationEnabled(context: Context): Boolean
```
- Return `true` nếu battery optimization đang BẬT (bad - có thể kill service)
- Return `false` nếu app đã được whitelist (good - service sẽ chạy tốt)

#### D. Kiểm tra Full Screen Intent Permission
```kotlin
fun canUseFullScreenIntent(context: Context): Boolean
```
- Kiểm tra quyền USE_FULL_SCREEN_INTENT (Android 14+)
- Return `true` nếu có quyền hoặc Android < 14

#### E. Request Disable Battery Optimization
```kotlin
fun requestDisableBatteryOptimization(context: Context)
```
- Mở dialog để request tắt battery optimization

#### F. Request Full Screen Intent Permission
```kotlin
fun requestFullScreenIntentPermission(context: Context)
```
- Mở settings để cấp quyền USE_FULL_SCREEN_INTENT (Android 14+)

#### G. Kiểm tra tất cả settings
```kotlin
fun checkAllNotificationSettings(context: Context, channelId: String)
```
- Kiểm tra và log tất cả các settings
- Hữu ích cho debugging

#### H. Lấy danh sách vấn đề
```kotlin
fun getNotificationIssues(context: Context, channelId: String): List<String>
```
- Return danh sách các vấn đề về notification settings
- Ví dụ: ["Thông báo đã bị tắt", "Tối ưu pin có thể kill service"]

### 3. Tích hợp vào CallBackgroundService

```kotlin
override fun onCreate() {
    super.onCreate()
    
    callManager = CallManager.getInstance()
    contactLookupHelper = ContactLookupHelper(this)
    
    // Tạo notification channel
    createNotificationChannel()
    
    // Kiểm tra notification settings và battery optimization
    checkNotificationSettings()
}

private fun checkNotificationSettings() {
    // Kiểm tra tất cả settings
    NotificationHelper.checkAllNotificationSettings(this, CHANNEL_ID)
    
    // Lấy danh sách vấn đề
    val issues = NotificationHelper.getNotificationIssues(this, CHANNEL_ID)
    
    if (issues.isNotEmpty()) {
        Log.w(TAG, "Found ${issues.size} notification issue(s)")
        issues.forEach { Log.w(TAG, "  - $it") }
    } else {
        Log.d(TAG, "✅ All notification settings are optimal!")
    }
}
```

## Luồng kiểm tra

### Khi CallBackgroundService khởi động:

```
1. onCreate() được gọi
2. createNotificationChannel() - Tạo channel
3. checkNotificationSettings() - Kiểm tra settings
   ↓
   a. Kiểm tra notifications enabled?
   b. Kiểm tra channel enabled? (Android 8.0+)
   c. Kiểm tra battery optimization?
   d. Kiểm tra full screen intent? (Android 14+)
   ↓
4. Log warnings nếu có vấn đề
5. Service tiếp tục chạy
```

### Log output mẫu:

#### Trường hợp tốt (không có vấn đề):
```
CallBackgroundService: Checking notification settings...
CallBackgroundService: === Checking Notification Settings ===
CallBackgroundService: Notifications enabled: true
CallBackgroundService: Channel 'call_background_channel' enabled: true
CallBackgroundService: Battery optimization enabled (bad): false
CallBackgroundService: Can use full screen intent: true
CallBackgroundService: === End Notification Settings ===
CallBackgroundService: ✅ All notification settings are optimal!
```

#### Trường hợp có vấn đề:
```
CallBackgroundService: Checking notification settings...
CallBackgroundService: === Checking Notification Settings ===
CallBackgroundService: Notifications enabled: true
CallBackgroundService: Channel 'call_background_channel' enabled: false
CallBackgroundService: Battery optimization enabled (bad): true
CallBackgroundService: Can use full screen intent: false
CallBackgroundService: === End Notification Settings ===
CallBackgroundService: Found 3 notification issue(s):
CallBackgroundService:   1. Kênh thông báo cuộc gọi đã bị tắt
CallBackgroundService:   2. Tối ưu pin có thể kill service nền
CallBackgroundService:   3. Không có quyền hiển thị full screen khi màn hình khóa
CallBackgroundService: To fix these issues:
CallBackgroundService:   - Enable notification channel: Cuộc gọi đang diễn ra
CallBackgroundService:   - Disable battery optimization for this app
CallBackgroundService:   - This will prevent the service from being killed
CallBackgroundService:   - Grant USE_FULL_SCREEN_INTENT permission
```

## Cách sử dụng trong code khác

### Trong PermissionActivity hoặc SettingsActivity:

```kotlin
// Kiểm tra và hiển thị cảnh báo
val issues = NotificationHelper.getNotificationIssues(this, CHANNEL_ID)
if (issues.isNotEmpty()) {
    // Hiển thị dialog hoặc warning
    showNotificationWarning(issues)
}

// Request disable battery optimization
if (NotificationHelper.isBatteryOptimizationEnabled(this)) {
    NotificationHelper.requestDisableBatteryOptimization(this)
}

// Request full screen intent (Android 14+)
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
    if (!NotificationHelper.canUseFullScreenIntent(this)) {
        NotificationHelper.requestFullScreenIntentPermission(this)
    }
}

// Mở notification channel settings
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    NotificationHelper.openNotificationChannelSettings(this, CHANNEL_ID)
}
```

## Test Cases

### ✅ Test 1: Kiểm tra với battery optimization BẬT
**Các bước:**
1. Cài đặt app
2. Gọi đến máy
3. Kiểm tra logcat

**Kết quả mong đợi:**
```
CallBackgroundService: Battery optimization enabled (bad): true
CallBackgroundService: Found 1 notification issue(s):
CallBackgroundService:   1. Tối ưu pin có thể kill service nền
```

### ✅ Test 2: Tắt notification channel rồi gọi
**Các bước:**
1. Settings → Apps → MyCall → Notifications
2. Tắt "Cuộc gọi đang diễn ra" channel
3. Gọi đến máy
4. Kiểm tra logcat

**Kết quả mong đợi:**
```
CallBackgroundService: Channel 'call_background_channel' enabled: false
CallBackgroundService: Found 1 notification issue(s):
CallBackgroundService:   1. Kênh thông báo cuộc gọi đã bị tắt
```

### ✅ Test 3: Android 14+ không có USE_FULL_SCREEN_INTENT
**Các bước:**
1. Chạy trên Android 14+ emulator/device
2. Không cấp USE_FULL_SCREEN_INTENT permission
3. Gọi đến máy

**Kết quả mong đợi:**
```
CallBackgroundService: Can use full screen intent: false
CallBackgroundService: Found 1 notification issue(s):
CallBackgroundService:   1. Không có quyền hiển thị full screen khi màn hình khóa
```

### ✅ Test 4: Tất cả settings tối ưu
**Các bước:**
1. Tắt battery optimization cho app
2. Bật tất cả notification channels
3. Cấp USE_FULL_SCREEN_INTENT (Android 14+)
4. Gọi đến máy

**Kết quả mong đợi:**
```
CallBackgroundService: ✅ All notification settings are optimal!
```

## Permissions Android Version Matrix

| Permission | Min API | Required For |
|-----------|---------|--------------|
| `USE_FULL_SCREEN_INTENT` | 34 (Android 14) | Full screen notification on lock screen |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | 23 (Android 6.0) | Request whitelist from battery optimization |
| `POST_NOTIFICATIONS` | 33 (Android 13) | Show notifications |
| `FOREGROUND_SERVICE` | 28 (Android 9) | Run foreground service |
| `FOREGROUND_SERVICE_PHONE_CALL` | 34 (Android 14) | Foreground service type for calls |

## Files đã thay đổi

1. **app/src/main/AndroidManifest.xml**
   - Thêm `USE_FULL_SCREEN_INTENT` permission
   - Thêm `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` permission

2. **app/src/main/java/com/example/mycall/utils/NotificationHelper.kt** (NEW)
   - Helper class để kiểm tra notification settings
   - Methods để request permissions và mở settings

3. **app/src/main/java/com/example/mycall/service/CallBackgroundService.kt**
   - Import `NotificationHelper`
   - Thêm `checkNotificationSettings()` method
   - Gọi trong `onCreate()`

## Debug Commands

```bash
# Kiểm tra logs notification settings
adb logcat -s CallBackgroundService NotificationHelper

# Kiểm tra battery optimization status
adb shell dumpsys battery
adb shell dumpsys deviceidle whitelist

# Kiểm tra notification settings
adb shell dumpsys notification

# Force stop app (test battery optimization)
adb shell am force-stop com.example.mycall
```

## Khuyến nghị cho người dùng

### Để đảm bảo nhận được thông báo cuộc gọi:

1. **Tắt Battery Optimization:**
   - Settings → Apps → MyCall → Battery → Unrestricted
   
2. **Bật Notifications:**
   - Settings → Apps → MyCall → Notifications → Enable all

3. **Bật Notification Channel:**
   - Settings → Apps → MyCall → Notifications → "Cuộc gọi đang diễn ra" → Enable

4. **Cấp Full Screen Intent (Android 14+):**
   - Settings → Apps → MyCall → Notifications → Full screen intent → Allow

## Lợi ích

✅ **Phát hiện sớm vấn đề** - Log warnings khi có settings không tối ưu  
✅ **Dễ debug** - Chi tiết log giúp tìm nguyên nhân notification không hiển thị  
✅ **Hướng dẫn khắc phục** - Log cách fix cho từng vấn đề  
✅ **Tương thích đa phiên bản** - Hoạt động từ Android 7.0 đến Android 15  
✅ **Không crash** - Graceful handling khi không có permission  
✅ **Helper reusable** - NotificationHelper có thể dùng cho features khác

## Kết luận

Sau khi implement:
- ✅ Có đầy đủ permissions cần thiết
- ✅ Tự động kiểm tra notification settings khi service khởi động
- ✅ Log warnings chi tiết nếu có vấn đề
- ✅ Dễ dàng debug và khắc phục vấn đề
- ✅ Tương thích với tất cả phiên bản Android

Developer và người dùng có thể dễ dàng phát hiện và khắc phục các vấn đề liên quan đến notification settings.

