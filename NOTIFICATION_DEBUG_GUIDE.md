# Notification Debug Guide

## Vấn đề: Thông báo cuộc gọi không hiển thị

### Các bước debug:

#### 1. Kiểm tra Logcat
Mở Logcat và lọc theo tag `CallBackgroundService` và `CallActivity` để xem:

```
CallActivity: Starting CallBackgroundService...
CallActivity: Caller name: [tên]
CallActivity: Caller number: [số]
CallActivity: CallBackgroundService start result: [kết quả]
CallBackgroundService: CallBackgroundService started
CallBackgroundService: Creating notification...
CallBackgroundService: Notification created successfully
```

#### 2. Kiểm tra quyền notification
Đảm bảo ứng dụng có quyền hiển thị notification:
- Vào Settings > Apps > MyCall > Notifications
- Bật "Allow notifications"

#### 3. Kiểm tra notification channel
- Vào Settings > Apps > MyCall > Notifications
- Tìm channel "Cuộc gọi đang diễn ra"
- Đảm bảo channel được bật

#### 4. Kiểm tra Do Not Disturb
- Đảm bảo Do Not Disturb không chặn notification
- Kiểm tra cài đặt DND cho ứng dụng

#### 5. Test notification thủ công
Thêm code test vào CallActivity để kiểm tra:

```kotlin
// Thêm vào CallActivity để test
private fun testNotification() {
    val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val channelId = "test_channel"
    
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            channelId,
            "Test Channel",
            NotificationManager.IMPORTANCE_HIGH
        )
        notificationManager.createNotificationChannel(channel)
    }
    
    val notification = NotificationCompat.Builder(this, channelId)
        .setContentTitle("Test Notification")
        .setContentText("This is a test notification")
        .setSmallIcon(R.drawable.ic_phone)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .build()
    
    notificationManager.notify(999, notification)
}
```

### Các nguyên nhân có thể:

1. **Quyền notification bị tắt**
2. **Notification channel bị tắt**
3. **Do Not Disturb chặn notification**
4. **Service không được khởi động**
5. **Notification bị ẩn bởi hệ thống**
6. **Icon notification không tồn tại**

### Giải pháp:

#### 1. Thêm kiểm tra quyền notification
```kotlin
private fun checkNotificationPermission(): Boolean {
    val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        notificationManager.areNotificationsEnabled()
    } else {
        true
    }
}
```

#### 2. Thêm kiểm tra notification channel
```kotlin
private fun checkNotificationChannel(): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = notificationManager.getNotificationChannel("call_background_channel")
        return channel?.importance != NotificationManager.IMPORTANCE_NONE
    }
    return true
}
```

#### 3. Thêm fallback notification
Nếu notification chính không hiển thị, tạo notification đơn giản hơn:

```kotlin
private fun createSimpleNotification(): Notification {
    return NotificationCompat.Builder(this, "simple_channel")
        .setContentTitle("Cuộc gọi đang diễn ra")
        .setContentText("$callerName - $callerNumber")
        .setSmallIcon(android.R.drawable.ic_menu_call)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setOngoing(true)
        .build()
}
```

### Lệnh kiểm tra nhanh:

1. **Kiểm tra service có chạy:**
   ```bash
   adb shell dumpsys activity services | grep CallBackgroundService
   ```

2. **Kiểm tra notification:**
   ```bash
   adb shell dumpsys notification | grep "Cuộc gọi đang diễn ra"
   ```

3. **Xóa tất cả notification:**
   ```bash
   adb shell service call notification 1
   ```
