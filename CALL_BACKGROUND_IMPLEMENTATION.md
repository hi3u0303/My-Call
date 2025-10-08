# Call Background Implementation

## Tổng quan
Đã cải thiện hệ thống cuộc gọi để duy trì cuộc gọi khi người dùng thoát khỏi màn hình cuộc gọi và hiển thị thông báo cho phép quay lại màn hình cuộc gọi.

## Các thay đổi chính

### 1. CallBackgroundService
- **Vị trí**: `app/src/main/java/com/example/mycall/service/CallBackgroundService.kt`
- **Cải thiện**:
  - Thêm action `open_from_notification` để xử lý khi người dùng nhấn vào notification
  - Cải thiện method `updateNotification()` để cập nhật thông báo theo thời gian thực
  - Đảm bảo service chỉ dừng khi cuộc gọi thực sự kết thúc (DISCONNECTED)
  - Thêm logic kiểm tra service đang chạy để tránh khởi động trùng lặp

### 2. CallActivity
- **Vị trí**: `app/src/main/java/com/example/mycall/ui/call/CallActivity.kt`
- **Cải thiện**:
  - Thêm xử lý action `open_from_notification` khi mở từ notification
  - Thêm method `isCallBackgroundServiceRunning()` để kiểm tra service đang chạy
  - Cải thiện `onBackPressed()` để ẩn activity thay vì kết thúc cuộc gọi
  - Thêm `onPause()` để xử lý khi activity bị pause
  - Đảm bảo cuộc gọi không bị kết thúc khi activity bị đóng

### 3. IncomingCallActivity
- **Vị trí**: `app/src/main/java/com/example/mycall/ui/call/IncomingCallActivity.kt`
- **Cải thiện**:
  - Cải thiện `onDestroy()` để không ẩn notification khi activity bị đóng
  - Thêm `onBackPressed()` để từ chối cuộc gọi khi nhấn back
  - Thêm `onPause()` để xử lý khi activity bị pause
  - Đảm bảo cuộc gọi đến vẫn tiếp tục khi activity bị đóng

## Luồng hoạt động

### Khi cuộc gọi bắt đầu:
1. `CallActivity` hoặc `IncomingCallActivity` được khởi động
2. `CallBackgroundService` được khởi động với notification
3. Notification hiển thị thông tin cuộc gọi và thời gian

### Khi người dùng thoát khỏi màn hình cuộc gọi:
1. Activity bị ẩn nhưng cuộc gọi vẫn tiếp tục
2. `CallBackgroundService` tiếp tục chạy với notification
3. Notification hiển thị thông tin cuộc gọi đang diễn ra

### Khi người dùng nhấn vào notification:
1. `CallActivity` được mở lại với thông tin cuộc gọi hiện tại
2. Cuộc gọi vẫn tiếp tục bình thường
3. UI được cập nhật với trạng thái cuộc gọi hiện tại

### Khi cuộc gọi kết thúc:
1. `CallBackgroundService` tự động dừng
2. Notification được ẩn
3. Tất cả activity liên quan được đóng

## Tính năng mới

### 1. Duy trì cuộc gọi khi thoát khỏi màn hình
- Cuộc gọi không bị kết thúc khi người dùng thoát khỏi màn hình
- `CallBackgroundService` chạy foreground để duy trì cuộc gọi
- Notification hiển thị liên tục cho đến khi cuộc gọi kết thúc

### 2. Quay lại màn hình cuộc gọi từ notification
- Nhấn vào notification sẽ mở lại `CallActivity`
- Thông tin cuộc gọi được khôi phục đầy đủ
- UI được cập nhật với trạng thái cuộc gọi hiện tại

### 3. Xử lý lifecycle tốt hơn
- Activity không kết thúc cuộc gọi khi bị đóng
- Service tự động quản lý trạng thái cuộc gọi
- Notification được cập nhật theo thời gian thực

## Cách sử dụng

1. **Khi đang trong cuộc gọi**: Người dùng có thể thoát khỏi màn hình cuộc gọi bằng cách:
   - Nhấn nút Back (activity sẽ bị ẩn)
   - Chuyển sang ứng dụng khác
   - Khóa màn hình

2. **Để quay lại màn hình cuộc gọi**: Nhấn vào notification "Cuộc gọi đang diễn ra"

3. **Để kết thúc cuộc gọi**: Sử dụng nút "Kết thúc" trong notification hoặc mở lại màn hình cuộc gọi

## Lưu ý kỹ thuật

- Service sử dụng `START_STICKY` để đảm bảo chạy liên tục
- Notification có priority cao để hiển thị trên màn hình khóa
- Sử dụng `PendingIntent` để xử lý action từ notification
- Kiểm tra quyền notification trước khi hiển thị
- Xử lý exception để tránh crash khi cập nhật notification
