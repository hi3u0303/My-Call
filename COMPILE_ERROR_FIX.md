# Compile Error Fix

## Vấn đề
Lỗi compile khi build ứng dụng:
```
e: file:///D:/project/myCall/app/src/main/java/com/example/mycall/ui/call/CallActivity.kt:764:85 Unresolved reference 'NotificationManager'.
e: file:///D:/project/myCall/app/src/main/java/com/example/mycall/ui/call/CallActivity.kt:765:20 Unresolved reference 'Build'.
e: file:///D:/project/myCall/app/src/main/java/com/example/mycall/ui/call/CallActivity.kt:765:45 Unresolved reference 'Build'.
e: file:///D:/project/myCall/app/src/main/java/com/example/mycall/ui/call/CallActivity.kt:766:47 Unresolved reference 'areNotificationsEnabled'.
```

## Nguyên nhân
Thiếu import cho các class cần thiết trong CallActivity:
- `NotificationManager` - để kiểm tra quyền notification
- `Build` - để kiểm tra phiên bản Android
- `areNotificationsEnabled()` - method của NotificationManager

## Giải pháp
Thêm các import cần thiết vào đầu file CallActivity.kt:

```kotlin
import android.app.NotificationManager
import android.os.Build
```

## Kết quả
- ✅ Lỗi compile đã được khắc phục
- ✅ Ứng dụng có thể build thành công
- ✅ Method `checkNotificationPermission()` hoạt động đúng
- ✅ Kiểm tra quyền notification cho Android N+

## Lưu ý
Khi thêm method mới sử dụng các class Android, cần đảm bảo:
1. Import đầy đủ các class cần thiết
2. Kiểm tra compatibility với các phiên bản Android khác nhau
3. Test trên các thiết bị khác nhau
