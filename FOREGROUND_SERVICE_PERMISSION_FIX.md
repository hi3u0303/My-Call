# Foreground Service Permission Fix

## Vấn đề
Lỗi `SecurityException: Permission Denial: startForeground from pid=26053, uid=11866 requires android.permission.FOREGROUND_SERVICE` xảy ra khi cố gắng khởi động `CallBackgroundService` với foreground service.

## Nguyên nhân
- Android 14+ yêu cầu quyền `FOREGROUND_SERVICE` để chạy foreground service
- Thiếu quyền `FOREGROUND_SERVICE_PHONE_CALL` cho loại service cuộc gọi
- Cần khai báo đúng foreground service type trong service

## Giải pháp đã áp dụng

### 1. Thêm quyền vào AndroidManifest.xml
```xml
<!-- Foreground service permission for Android 14+ -->
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_PHONE_CALL" />
```

### 2. Cập nhật CallBackgroundService
- Sử dụng `ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL` cho Android P+
- Giữ backward compatibility cho các phiên bản Android cũ hơn

```kotlin
// Bắt đầu foreground service với notification
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
    startForeground(NOTIFICATION_ID, createCallNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL)
} else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
    startForeground(NOTIFICATION_ID, createCallNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL)
} else {
    startForeground(NOTIFICATION_ID, createCallNotification())
}
```

### 3. Cập nhật service declaration
```xml
<service
    android:name=".service.CallBackgroundService"
    android:exported="false"
    android:foregroundServiceType="phoneCall" />
```

## Kết quả
- ✅ Service có thể khởi động thành công
- ✅ Notification cuộc gọi hiển thị đúng cách
- ✅ Tương thích với Android 14+ và các phiên bản cũ hơn
- ✅ Tuân thủ các quy định bảo mật của Android

## Lưu ý
- Quyền `FOREGROUND_SERVICE` là bắt buộc cho Android 14+
- Quyền `FOREGROUND_SERVICE_PHONE_CALL` cần thiết cho foreground service loại cuộc gọi
- Service type phải khớp với quyền được khai báo
