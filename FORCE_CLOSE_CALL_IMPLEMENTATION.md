# Force Close Call Implementation

## Tổng quan
Đã cải thiện hệ thống cuộc gọi để xử lý trường hợp người dùng thoát hẳn ứng dụng (force close) trong khi đang cuộc gọi. Cuộc gọi vẫn tiếp tục chạy dưới nền với notification, và người dùng có thể quay lại màn hình cuộc gọi bằng cách nhấn vào notification.

## Các thay đổi chính

### 1. CallBackgroundService
- **Vị trí**: `app/src/main/java/com/example/mycall/service/CallBackgroundService.kt`
- **Cải thiện**:
  - Thêm `EXTRA_CALL_TYPE` để phân biệt cuộc gọi đi/đến
  - Thêm method `createOpenCallIntent()` để mở đúng activity dựa trên loại cuộc gọi
  - Cải thiện logic phát hiện trạng thái cuộc gọi khi mở từ notification
  - Thêm `onTaskRemoved()` để xử lý khi ứng dụng bị force close
  - Service sử dụng `START_STICKY` để tự động khởi động lại nếu bị kill

### 2. CallActivity
- **Vị trí**: `app/src/main/java/com/example/mycall/ui/call/CallActivity.kt`
- **Cải thiện**:
  - Truyền `call_type = "outgoing"` cho service
  - Xử lý action `open_from_notification` khi mở từ notification
  - Cải thiện lifecycle để không kết thúc cuộc gọi khi activity bị đóng

### 3. IncomingCallActivity
- **Vị trí**: `app/src/main/java/com/example/mycall/ui/call/IncomingCallActivity.kt`
- **Cải thiện**:
  - Thêm method `startCallBackgroundService()` để khởi động service cho cuộc gọi đến
  - Truyền `call_type = "incoming"` cho service
  - Xử lý action `open_from_notification` khi mở từ notification
  - Cải thiện lifecycle để không kết thúc cuộc gọi khi activity bị đóng

## Luồng hoạt động

### Khi cuộc gọi bắt đầu:
1. **Cuộc gọi đi**: `CallActivity` khởi động → `CallBackgroundService` chạy với `call_type = "outgoing"`
2. **Cuộc gọi đến**: `IncomingCallActivity` khởi động → `CallBackgroundService` chạy với `call_type = "incoming"`

### Khi người dùng thoát hẳn ứng dụng (force close):
1. Activity bị đóng nhưng `CallBackgroundService` vẫn chạy foreground
2. Notification hiển thị thông tin cuộc gọi đang diễn ra
3. Cuộc gọi tiếp tục chạy bình thường

### Khi người dùng nhấn vào notification:
1. **Cuộc gọi đi**: Mở `CallActivity` với thông tin cuộc gọi
2. **Cuộc gọi đến đang đổ chuông**: Mở `IncomingCallActivity` với UI cuộc gọi đến
3. **Cuộc gọi đến đã trả lời**: Mở `CallActivity` với thông tin cuộc gọi

### Khi cuộc gọi kết thúc:
1. `CallBackgroundService` tự động dừng
2. Notification được ẩn
3. Tất cả activity liên quan được đóng

## Tính năng mới

### 1. Xử lý force close ứng dụng
- Cuộc gọi không bị kết thúc khi ứng dụng bị force close
- `CallBackgroundService` chạy foreground để duy trì cuộc gọi
- Notification hiển thị liên tục cho đến khi cuộc gọi kết thúc

### 2. Mở đúng activity từ notification
- **Cuộc gọi đi**: Luôn mở `CallActivity`
- **Cuộc gọi đến đang đổ chuông**: Mở `IncomingCallActivity`
- **Cuộc gọi đến đã trả lời**: Mở `CallActivity`

### 3. Phát hiện trạng thái cuộc gọi
- Service tự động phát hiện trạng thái cuộc gọi hiện tại
- Mở activity phù hợp dựa trên trạng thái và loại cuộc gọi
- Thông tin cuộc gọi được khôi phục đầy đủ

### 4. Xử lý lifecycle tốt hơn
- Service sử dụng `START_STICKY` để tự động khởi động lại
- Xử lý `onTaskRemoved()` khi ứng dụng bị force close
- Activity không kết thúc cuộc gọi khi bị đóng

## Cách sử dụng

### 1. Khi đang trong cuộc gọi:
- Người dùng có thể thoát hẳn ứng dụng (force close)
- Cuộc gọi vẫn tiếp tục chạy dưới nền
- Notification hiển thị thông tin cuộc gọi

### 2. Để quay lại màn hình cuộc gọi:
- Nhấn vào notification "Cuộc gọi đang diễn ra"
- Hệ thống sẽ mở đúng activity dựa trên loại và trạng thái cuộc gọi

### 3. Để kết thúc cuộc gọi:
- Sử dụng nút "Kết thúc" trong notification
- Hoặc mở lại màn hình cuộc gọi và sử dụng nút kết thúc

## Lưu ý kỹ thuật

- Service sử dụng `START_STICKY` để đảm bảo chạy liên tục
- Notification có priority cao để hiển thị trên màn hình khóa
- Sử dụng `PendingIntent` để xử lý action từ notification
- Phân biệt cuộc gọi đi/đến bằng `call_type`
- Xử lý trạng thái cuộc gọi để mở đúng activity
- Kiểm tra quyền notification trước khi hiển thị
- Xử lý exception để tránh crash khi cập nhật notification

## Kết quả

✅ **Cuộc gọi tiếp tục chạy khi ứng dụng bị force close**
✅ **Notification hiển thị thông tin cuộc gọi đang diễn ra**
✅ **Mở đúng activity khi nhấn vào notification**
✅ **Xử lý lifecycle tốt hơn khi ứng dụng bị kill**
✅ **Phát hiện trạng thái cuộc gọi chính xác**
