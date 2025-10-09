# Fix: Notification không hiển thị trên Android phiên bản thấp

## Vấn đề
Thông báo cuộc gọi không hiển thị trên các thiết bị Android phiên bản thấp (Android 7.x và thấp hơn - API < 26).

## Nguyên nhân
Một số API notification mới không tương thích với Android phiên bản thấp:
1. **`setTimeoutAfter()`** - Chỉ có từ API 26+ (Android 8.0)
2. **`setColorized()`** - Chỉ có từ API 26+ (Android 8.0)
3. **`setForegroundServiceBehavior()`** - Chỉ có từ API 29+ (Android 10)
4. **`setBypassDnd()`** - Chỉ có từ API 26+ (Android 8.0)

Khi gọi các API này trên Android < 8.0, app sẽ crash hoặc notification không được tạo.

## Giải pháp

### 1. Wrap các API mới trong version check

#### A. createNotificationChannel()
```kotlin
private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Hiển thị thông báo cuộc gọi đang diễn ra"
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            enableVibration(true)
            enableLights(true)
            
            // setBypassDnd chỉ có trên API 26+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                setBypassDnd(true)
            }
            setSound(null, null)
        }
        
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    } else {
        Log.d(TAG, "Android version < O, notification channel not required")
    }
}
```

#### B. createIncomingCallNotification()
```kotlin
private fun createIncomingCallNotification(): Notification {
    // ... setup intents ...
    
    // Tạo notification builder cơ bản (tương thích tất cả phiên bản)
    val notificationBuilder = NotificationCompat.Builder(this, CHANNEL_ID)
        .setContentTitle("Cuộc gọi đến")
        .setContentText(displayName)
        .setSubText(phoneNumber)
        .setSmallIcon(R.drawable.ic_phone)
        .setContentIntent(openIncomingCallPendingIntent)
        .addAction(R.drawable.ic_call_outgoing, "Từ chối", declinePendingIntent)
        .addAction(R.drawable.ic_phone, "Trả lời", answerPendingIntent)
        .setOngoing(true)
        .setAutoCancel(false)
        .setPriority(NotificationCompat.PRIORITY_MAX)
        .setCategory(NotificationCompat.CATEGORY_CALL)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setFullScreenIntent(openIncomingCallPendingIntent, true)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setDeleteIntent(null)
    
    // Thêm các thuộc tính chỉ có trên Android 8.0+
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        notificationBuilder.setTimeoutAfter(0)  // API 26+
        notificationBuilder.setColorized(true)  // API 26+
    }
    
    // Thêm foreground service behavior chỉ có trên Android 10+
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        notificationBuilder.setForegroundServiceBehavior(
            NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE
        )
    }
    
    return notificationBuilder.build()
}
```

#### C. createActiveCallNotification()
Tương tự như incoming call notification, wrap các API mới:

```kotlin
private fun createActiveCallNotification(): Notification {
    // ... setup intents ...
    
    val notificationBuilder = NotificationCompat.Builder(this, CHANNEL_ID)
        .setContentTitle("Cuộc gọi đang diễn ra")
        .setContentText("$displayName - $phoneNumber")
        // ... các thuộc tính cơ bản ...
        .setOngoing(true)
        .setAutoCancel(false)
        .setDeleteIntent(null)
    
    // API 26+ only
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        notificationBuilder.setTimeoutAfter(0)
        notificationBuilder.setColorized(true)
    }
    
    // API 29+ only
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        notificationBuilder.setForegroundServiceBehavior(
            NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE
        )
    }
    
    return notificationBuilder.build()
}
```

## Phiên bản Android và API levels

| Android Version | API Level | Notification Features |
|----------------|-----------|----------------------|
| Android 7.0 Nougat | 24 | NotificationCompat basic |
| Android 7.1 Nougat | 25 | NotificationCompat basic |
| **Android 8.0 Oreo** | **26** | **NotificationChannel, setTimeoutAfter, setColorized** |
| Android 8.1 Oreo | 27 | Same as 26 |
| Android 9 Pie | 28 | Same as 26 |
| **Android 10** | **29** | **setForegroundServiceBehavior** |
| Android 11 | 30 | Same as 29 |
| Android 12 | 31+ | Same as 29 |

## API Compatibility Matrix

| API Method | Min API | Alternative for older Android |
|-----------|---------|------------------------------|
| `setTimeoutAfter()` | 26 | Skip - notification won't timeout |
| `setColorized()` | 26 | Skip - default colors will be used |
| `setForegroundServiceBehavior()` | 29 | Skip - default behavior |
| `setBypassDnd()` | 26 | Skip - respect DND settings |
| `NotificationChannel` | 26 | Not needed - use priority instead |
| `setPriority()` | All | Use for Android < 8.0 |
| `setOngoing()` | All | Works on all versions ✅ |
| `setFullScreenIntent()` | All | Works on all versions ✅ |

## Files đã thay đổi

**app/src/main/java/com/example/mycall/service/CallBackgroundService.kt:**
- `createNotificationChannel()` - Wrap setBypassDnd trong version check
- `createIncomingCallNotification()` - Wrap setTimeoutAfter, setColorized, setForegroundServiceBehavior
- `createActiveCallNotification()` - Wrap setTimeoutAfter, setColorized, setForegroundServiceBehavior

## Test Cases

### ✅ Test trên Android 7.0 (API 24)
**Các bước:**
1. Cài đặt app trên thiết bị/emulator Android 7.0
2. Gọi đến máy

**Kết quả mong đợi:**
- ✅ Notification hiển thị bình thường
- ✅ Không crash
- ✅ Có các nút "Trả lời" và "Từ chối"
- ✅ Không thể xóa notification (setOngoing works)
- ⚠️ Không có màu sắc đặc biệt (setColorized skipped)
- ⚠️ Không bypass DND (setBypassDnd skipped)

### ✅ Test trên Android 8.0+ (API 26+)
**Các bước:**
1. Cài đặt app trên thiết bị/emulator Android 8.0+
2. Gọi đến máy

**Kết quả mong đợi:**
- ✅ Notification hiển thị với đầy đủ tính năng
- ✅ Có màu sắc nổi bật (setColorized works)
- ✅ Bypass DND (setBypassDnd works)
- ✅ Không timeout (setTimeoutAfter works)
- ✅ NotificationChannel được tạo đúng

### ✅ Test trên Android 10+ (API 29+)
**Các bước:**
1. Cài đặt app trên thiết bị/emulator Android 10+
2. Gọi đến máy

**Kết quả mong đợi:**
- ✅ Tất cả tính năng hoạt động
- ✅ Foreground service behavior IMMEDIATE works
- ✅ Notification hiển thị ngay lập tức

## Build Configuration

**build.gradle.kts:**
```kotlin
android {
    compileSdk = 35
    
    defaultConfig {
        minSdk = 24  // Hỗ trợ từ Android 7.0
        targetSdk = 35
    }
}
```

## Backward Compatibility Strategy

### Cách tiếp cận:
1. **Progressive Enhancement** - Thêm features cho Android mới hơn
2. **Graceful Degradation** - Vẫn hoạt động trên Android cũ
3. **Version Checks** - Kiểm tra API level trước khi dùng API mới

### Core features (hoạt động trên tất cả phiên bản):
- ✅ Notification hiển thị
- ✅ setOngoing (không thể xóa)
- ✅ setAutoCancel
- ✅ setPriority
- ✅ setCategory
- ✅ setFullScreenIntent
- ✅ Action buttons (Trả lời/Từ chối)

### Enhanced features (chỉ Android 8.0+):
- ✅ NotificationChannel
- ✅ setTimeoutAfter
- ✅ setColorized
- ✅ setBypassDnd

### Advanced features (chỉ Android 10+):
- ✅ setForegroundServiceBehavior

## Logs để debug

```bash
# Check Android version
adb logcat -s CallBackgroundService | grep "Android version"

# Output example Android 7.x:
# CallBackgroundService: Android version < O, notification channel not required

# Output example Android 8.0+:
# CallBackgroundService: Creating notification channel...
# CallBackgroundService: Notification channel created successfully
```

## Kết luận

Sau khi implement các thay đổi này:

✅ **Notification hiển thị trên Android 7.0+**  
✅ **Không crash trên Android phiên bản thấp**  
✅ **Progressive enhancement cho Android mới hơn**  
✅ **Backward compatible với minSdk = 24**  
✅ **Core features hoạt động trên tất cả phiên bản**  
✅ **Enhanced features tự động bật trên Android 8.0+**

Người dùng trên bất kỳ phiên bản Android nào (từ 7.0 trở lên) đều có thể nhận được thông báo cuộc gọi, với các tính năng enhanced trên phiên bản mới hơn.

