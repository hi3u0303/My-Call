# Block Callers - Hướng dẫn sử dụng nhanh

## 🚀 Cách sử dụng chức năng Block Callers

### 1. Truy cập giao diện quản lý
```kotlin
// Từ bất kỳ Activity nào
val intent = Intent(this, BlockedNumbersActivity::class.java)
startActivity(intent)
```

### 2. Thêm số bị chặn
- Nhấn nút **+** (FloatingActionButton)
- Nhập số điện thoại
- Chọn phương pháp chặn phù hợp

### 3. Chọn phương pháp chặn
- **Ứng dụng**: Tự reject call trong app (nhanh nhất)
- **Hệ thống Android**: Dùng BlockedNumberContract (Android 7+)
- **Nhà mạng**: Chặn từ phía trạm (mô phỏng)

### 4. Quản lý danh sách
- Xem tất cả số bị chặn
- Xóa số khỏi danh sách
- Xem chi tiết thông tin số
- Thống kê chặn cuộc gọi

## 🔧 API sử dụng

### Thêm số bị chặn
```kotlin
val callScreeningHelper = CallScreeningHelper(context)

// Thêm vào tất cả phương pháp
callScreeningHelper.addBlockedNumberToAllMethods("+84123456789")

// Thêm vào phương pháp cụ thể
callScreeningHelper.addBlockedNumber("+84123456789") // App
callScreeningHelper.addBlockedNumberToSystem("+84123456789") // System
callScreeningHelper.addCarrierBlockedNumber("+84123456789") // Carrier
```

### Xóa số bị chặn
```kotlin
// Xóa khỏi tất cả phương pháp
callScreeningHelper.removeBlockedNumberFromAllMethods("+84123456789")

// Xóa khỏi phương pháp cụ thể
callScreeningHelper.removeBlockedNumber("+84123456789") // App
callScreeningHelper.removeBlockedNumberFromSystem("+84123456789") // System
callScreeningHelper.removeCarrierBlockedNumber("+84123456789") // Carrier
```

### Thiết lập phương pháp chặn
```kotlin
// Chọn phương pháp chặn
callScreeningHelper.setBlockingMethod(CallScreeningHelper.BLOCKING_METHOD_APP)
callScreeningHelper.setBlockingMethod(CallScreeningHelper.BLOCKING_METHOD_SYSTEM)
callScreeningHelper.setBlockingMethod(CallScreeningHelper.BLOCKING_METHOD_CARRIER)
```

### Kiểm tra số bị chặn
```kotlin
val isBlocked = callScreeningHelper.isBlockedNumber("+84123456789")
val numberInfo = callScreeningHelper.getNumberInfo("+84123456789")
```

### Lấy thống kê
```kotlin
val stats = callScreeningHelper.getBlockingStats()
println("App blocked: ${stats.appBlocked}")
println("System blocked: ${stats.systemBlocked}")
println("Carrier blocked: ${stats.carrierBlocked}")
println("Current method: ${stats.currentMethod}")
```

## 📱 Giao diện người dùng

### BlockedNumbersActivity
- Activity chính để quản lý số bị chặn
- Có toolbar với nút back
- Host Fragment quản lý

### BlockedNumbersFragment
- Hiển thị danh sách số bị chặn
- Card hiển thị phương pháp chặn hiện tại
- Nút thống kê và thêm số
- Empty state khi chưa có số nào

### Dialog quản lý
- **AddNumberDialog**: Thêm số mới
- **BlockingMethodDialog**: Chọn phương pháp chặn
- **BlockingStatsDialog**: Xem thống kê
- **NumberDetailsDialog**: Chi tiết số điện thoại

## ⚙️ Cấu hình

### Quyền cần thiết
```xml
<uses-permission android:name="android.permission.READ_PHONE_STATE" />
<uses-permission android:name="android.permission.CALL_PHONE" />
<uses-permission android:name="android.permission.ANSWER_PHONE_CALLS" />
<uses-permission android:name="android.permission.READ_CALL_LOG" />
<uses-permission android:name="android.permission.READ_CONTACTS" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

### Service đã đăng ký
```xml
<!-- CallScreeningService -->
<service
    android:name=".call.CallScreeningService"
    android:permission="android.permission.BIND_SCREENING_SERVICE"
    android:exported="true">
    <intent-filter>
        <action android:name="android.telecom.CallScreeningService" />
    </intent-filter>
</service>
```

## 🎯 Luồng hoạt động

### 1. Cuộc gọi đến
```
Cuộc gọi đến → CallScreeningService → Kiểm tra số khẩn cấp
                                    ↓
                              Kiểm tra số bị chặn
                                    ↓
                              Xử lý theo phương pháp
                                    ↓
                              Cho phép/Chặn cuộc gọi
```

### 2. Quản lý số bị chặn
```
Mở BlockedNumbersActivity → Hiển thị danh sách
                        ↓
                   Thêm/Xóa số
                        ↓
                   Cập nhật danh sách
```

## 🔍 Debug và Log

### Log tags
- `CallScreeningService`: Log cuộc gọi đến
- `CallScreeningHelper`: Log kiểm tra chặn
- `CarrierBlockingService`: Log API nhà mạng

### Kiểm tra trạng thái
```kotlin
// Kiểm tra quyền
val hasPermissions = PermissionHelper.hasBlockingPermissions(context)

// Kiểm tra phương pháp hiện tại
val currentMethod = callScreeningHelper.getBlockingMethod()

// Kiểm tra số cụ thể
val numberInfo = callScreeningHelper.getNumberInfo("+84123456789")
```

## 🚨 Lưu ý quan trọng

1. **Số khẩn cấp**: Luôn được cho phép (112, 113, 114, 115, 911, 999)
2. **Android 7+**: Hỗ trợ đầy đủ BlockedNumberContract
3. **Android cũ**: Chỉ hỗ trợ chặn trong ứng dụng
4. **Hiệu suất**: Ứng dụng > Hệ thống > Nhà mạng
5. **Bảo mật**: Không chặn số từ danh bạ (có thể cấu hình)

## 🎉 Kết luận

Chức năng Block Callers đã được triển khai hoàn chỉnh với 3 phương pháp chặn cuộc gọi khác nhau. Hệ thống linh hoạt, dễ sử dụng và có thể mở rộng trong tương lai!
