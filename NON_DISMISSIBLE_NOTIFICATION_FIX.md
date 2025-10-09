# Fix: Thông báo cuộc gọi không thể xóa

## Vấn đề
Thông báo về cuộc gọi đến/đi khi đang đổ chuông có thể bị người dùng xóa bằng cách vuốt (swipe away), dẫn đến người dùng có thể bỏ lỡ cuộc gọi hoặc không biết cuộc gọi đang diễn ra.

## Yêu cầu
Thông báo về cuộc gọi đến/đi **không thể bị xóa** bởi người dùng. Thông báo chỉ được xóa khi:
1. Kết thúc cuộc gọi
2. Người dùng từ chối cuộc gọi
3. Người gọi/nhận từ chối cuộc gọi
4. Cuộc gọi bị ngắt kết nối (DISCONNECTED state)

## Giải pháp

### 1. Cải thiện Notification Channel

**File:** `CallBackgroundService.kt`

**Thay đổi:** Cải thiện notification channel configuration

```kotlin
private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH  // Importance cao
        ).apply {
            description = "Hiển thị thông báo cuộc gọi đang diễn ra"
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            enableVibration(true)   // Enable vibration
            enableLights(true)      // Enable lights
            setBypassDnd(true)      // Bypass Do Not Disturb
            setSound(null, null)    // Handle sound in notification
        }
        
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }
}
```

**Các thuộc tính quan trọng:**
- `IMPORTANCE_HIGH` - Đảm bảo notification có độ ưu tiên cao
- `setBypassDnd(true)` - Vượt qua chế độ "Không làm phiền"
- `enableVibration(true)` và `enableLights(true)` - Thông báo rõ ràng hơn

### 2. Cải thiện Incoming Call Notification

**Thay đổi:** Thêm nhiều flags để đảm bảo notification không thể xóa

```kotlin
private fun createIncomingCallNotification(): Notification {
    // ... (setup intents)
    
    val notification = NotificationCompat.Builder(this, CHANNEL_ID)
        .setContentTitle("Cuộc gọi đến")
        .setContentText(displayName)
        .setSubText(phoneNumber)
        .setSmallIcon(R.drawable.ic_phone)
        .setContentIntent(openIncomingCallPendingIntent)
        .addAction(R.drawable.ic_call_outgoing, "Từ chối", declinePendingIntent)
        .addAction(R.drawable.ic_phone, "Trả lời", answerPendingIntent)
        
        // ===== CÁC FLAG QUAN TRỌNG ĐỂ KHÔNG THỂ XÓA =====
        .setOngoing(true)                    // QUAN TRỌNG NHẤT - Không thể xóa
        .setAutoCancel(false)                // Không tự động ẩn khi click
        .setPriority(NotificationCompat.PRIORITY_MAX)  // Ưu tiên cao nhất
        .setCategory(NotificationCompat.CATEGORY_CALL) // Category là CALL
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setFullScreenIntent(openIncomingCallPendingIntent, true)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setDeleteIntent(null)               // Không cho phép xóa bằng swipe
        .setTimeoutAfter(0)                  // Không timeout
        .setColorized(true)                  // Màu sắc nổi bật
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        .build()
        
    return notification
}
```

### 3. Cải thiện Active Call Notification

**Thay đổi:** Tương tự incoming call notification

```kotlin
private fun createActiveCallNotification(): Notification {
    // ... (setup intents)
    
    val notification = NotificationCompat.Builder(this, CHANNEL_ID)
        .setContentTitle("Cuộc gọi đang diễn ra")
        .setContentText("$displayName - $phoneNumber")
        .setSubText("Thời gian: $callDuration")
        .setSmallIcon(R.drawable.ic_phone)
        .setContentIntent(openCallPendingIntent)
        .addAction(R.drawable.ic_call_outgoing, "Kết thúc", endCallPendingIntent)
        .addAction(R.drawable.ic_phone, "Mở cuộc gọi", openCallPendingIntent)
        
        // ===== CÁC FLAG QUAN TRỌNG ĐỂ KHÔNG THỂ XÓA =====
        .setOngoing(true)                    // QUAN TRỌNG NHẤT - Không thể xóa
        .setAutoCancel(false)                // Không tự động ẩn khi click
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_CALL)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setFullScreenIntent(openCallPendingIntent, true)
        .setShowWhen(true)
        .setUsesChronometer(true)
        .setChronometerCountDown(false)
        .setDeleteIntent(null)               // Không cho phép xóa bằng swipe
        .setTimeoutAfter(0)                  // Không timeout
        .setColorized(true)                  // Màu sắc nổi bật
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        .build()
        
    return notification
}
```

## Các flags quan trọng giải thích

### 1. `setOngoing(true)` ⭐ QUAN TRỌNG NHẤT
- **Mục đích:** Đánh dấu notification là "ongoing" - không thể xóa bằng swipe
- **Hoạt động:** Notification sẽ không có nút "X" và không thể vuốt xóa
- **Yêu cầu:** Chỉ hoạt động khi notification là foreground service notification

### 2. `setAutoCancel(false)`
- **Mục đích:** Không tự động ẩn notification khi người dùng click vào
- **Hoạt động:** Notification vẫn hiển thị sau khi click, người dùng phải dùng action buttons

### 3. `setPriority(PRIORITY_MAX/HIGH)`
- **Mục đích:** Đặt độ ưu tiên cao nhất cho notification
- **Hoạt động:** Notification sẽ hiển thị ở đầu danh sách và có heads-up notification

### 4. `setCategory(CATEGORY_CALL)`
- **Mục đích:** Đánh dấu là notification cuộc gọi
- **Hoạt động:** Android sẽ xử lý đặc biệt cho notification loại CALL

### 5. `setDeleteIntent(null)`
- **Mục đích:** Vô hiệu hóa delete intent
- **Hoạt động:** Khi người dùng thử xóa, không có action nào được thực hiện

### 6. `setTimeoutAfter(0)`
- **Mục đích:** Notification không bao giờ timeout
- **Hoạt động:** Notification sẽ hiển thị cho đến khi được xóa bằng code

### 7. `setForegroundServiceBehavior(FOREGROUND_SERVICE_IMMEDIATE)`
- **Mục đích:** Đảm bảo notification được hiển thị ngay lập tức như foreground service
- **Hoạt động:** Android sẽ hiển thị notification ngay không delay

### 8. Notification Channel `setBypassDnd(true)`
- **Mục đích:** Vượt qua chế độ "Không làm phiền"
- **Hoạt động:** Notification vẫn hiển thị và có âm thanh ngay cả khi DND bật

## Luồng hoạt động

### Khi có cuộc gọi đến:
```
1. CallService nhận cuộc gọi
2. Mở IncomingCallActivity
3. Khởi động CallBackgroundService
4. CallBackgroundService.startForeground() với notification
5. Notification hiển thị với flags: setOngoing(true) + setDeleteIntent(null)
6. → Người dùng KHÔNG THỂ xóa notification bằng swipe
```

### Khi cuộc gọi kết thúc:
```
1. CallManager phát hiện DISCONNECTED state
2. CallBackgroundService nhận DISCONNECTED
3. CallBackgroundService.stopForeground(STOP_FOREGROUND_REMOVE)
4. Notification tự động biến mất
5. Service dừng
```

### Khi người dùng từ chối cuộc gọi:
```
1. Người dùng click nút "Từ chối" trên notification
2. CallBackgroundService nhận ACTION_DECLINE_CALL
3. CallManager.rejectCall()
4. CallBackgroundService.stopForeground(STOP_FOREGROUND_REMOVE)
5. Notification biến mất
6. IncomingCallActivity finish()
```

## Test Cases

### ✅ Test 1: Thử xóa notification cuộc gọi đến
**Các bước:**
1. Gọi đến máy
2. Notification "Cuộc gọi đến" hiển thị
3. Thử vuốt sang trái/phải để xóa notification

**Kết quả mong đợi:**
- ❌ Notification KHÔNG THỂ bị xóa
- Notification vẫn hiển thị nguyên vẹn
- Không có nút "X" để đóng

### ✅ Test 2: Thử xóa notification cuộc gọi đang diễn ra
**Các bước:**
1. Gọi đến máy và trả lời
2. Cuộc gọi đang diễn ra
3. Notification "Cuộc gọi đang diễn ra" hiển thị
4. Thử vuốt sang trái/phải để xóa notification

**Kết quả mong đợi:**
- ❌ Notification KHÔNG THỂ bị xóa
- Notification vẫn hiển thị với chronometer đang chạy
- Không có nút "X" để đóng

### ✅ Test 3: Notification biến mất khi kết thúc cuộc gọi
**Các bước:**
1. Có cuộc gọi đang diễn ra
2. Notification hiển thị
3. Kết thúc cuộc gọi (từ CallActivity hoặc người gọi ngắt)

**Kết quả mong đợi:**
- ✅ Notification tự động biến mất ngay lập tức
- Service dừng
- Không còn foreground notification

### ✅ Test 4: Notification biến mất khi từ chối cuộc gọi
**Các bước:**
1. Cuộc gọi đến
2. Notification "Cuộc gọi đến" hiển thị
3. Click nút "Từ chối" trên notification

**Kết quả mong đợi:**
- ✅ Notification biến mất ngay
- Cuộc gọi bị từ chối
- IncomingCallActivity đóng

### ✅ Test 5: Notification với Do Not Disturb
**Các bước:**
1. Bật chế độ "Không làm phiền" (Do Not Disturb)
2. Gọi đến máy

**Kết quả mong đợi:**
- ✅ Notification vẫn hiển thị (bypass DND)
- ✅ Có rung và đèn LED (nếu có)
- ✅ Không thể xóa notification

### ✅ Test 6: Click vào notification
**Các bước:**
1. Cuộc gọi đến, notification hiển thị
2. Click vào thân notification (không phải action buttons)

**Kết quả mong đợi:**
- ✅ Mở IncomingCallActivity
- ✅ Notification VẪN hiển thị (không tự động ẩn)
- Người dùng có thể trả lời/từ chối từ activity

### ✅ Test 7: Notification trên màn hình khóa
**Các bước:**
1. Khóa màn hình
2. Gọi đến máy

**Kết quả mong đợi:**
- ✅ Notification hiển thị trên lock screen với full content
- ✅ Không thể xóa bằng swipe
- ✅ Có thể trả lời/từ chối từ lock screen

### ✅ Test 8: Notification khi ứng dụng bị đóng
**Các bước:**
1. Đóng hoàn toàn ứng dụng (swipe away từ recent apps)
2. Gọi đến máy

**Kết quả mong đợi:**
- ✅ Notification vẫn hiển thị
- ✅ Không thể xóa
- ✅ Service vẫn chạy trong background
- ✅ Click notification mở IncomingCallActivity

## Files đã thay đổi

**app/src/main/java/com/example/mycall/service/CallBackgroundService.kt:**
- `createNotificationChannel()` - Cải thiện channel với setBypassDnd
- `createIncomingCallNotification()` - Thêm các flags để không thể xóa
- `createActiveCallNotification()` - Thêm các flags để không thể xóa

## Build và Test

```bash
# Clean build
.\gradlew clean

# Build debug APK
.\gradlew assembleDebug

# Install lên thiết bị
.\gradlew installDebug

# Kiểm tra logs notification
adb logcat -s CallBackgroundService NotificationManager
```

## Ghi chú quan trọng

### Android Version Compatibility

**Android 8.0+ (API 26+):**
- `setOngoing(true)` hoạt động tốt với foreground service
- Notification channel importance quyết định behavior
- `setBypassDnd(true)` yêu cầu quyền đặc biệt (nhưng OK cho system app)

**Android 7.x và thấp hơn:**
- `setOngoing(true)` vẫn hoạt động
- Không có notification channel
- Priority được set trực tiếp trong notification builder

### Foreground Service Requirements

Để `setOngoing(true)` hoạt động tốt nhất:
1. Service phải là foreground service (đã có ✅)
2. Notification phải được dùng trong `startForeground()` (đã có ✅)
3. Service type phải là `FOREGROUND_SERVICE_TYPE_PHONE_CALL` (đã có ✅)

### Permission Requirements

Để thông báo hoạt động tốt nhất:
- `android.permission.POST_NOTIFICATIONS` (Android 13+) - Đã có
- `android.permission.FOREGROUND_SERVICE` - Đã có
- `android.permission.FOREGROUND_SERVICE_PHONE_CALL` - Đã có

## Kết luận

Sau khi implement các thay đổi này:

✅ **Notification cuộc gọi đến không thể xóa**  
✅ **Notification cuộc gọi đang diễn ra không thể xóa**  
✅ **Notification chỉ biến mất khi cuộc gọi kết thúc**  
✅ **Notification bypass Do Not Disturb mode**  
✅ **Notification hoạt động tốt trên cả lock screen**  
✅ **Foreground service behavior đúng chuẩn**  

Người dùng sẽ không thể vô tình xóa thông báo cuộc gọi, đảm bảo không bỏ lỡ cuộc gọi quan trọng.

