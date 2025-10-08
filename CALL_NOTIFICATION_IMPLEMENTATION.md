# Call Notification Implementation

## Tổng quan
Đã cải thiện hệ thống thông báo cuộc gọi để hiển thị thông báo khi đang trong cuộc gọi đi/đến và chỉ tắt thông báo khi cuộc gọi kết thúc (disconnect).

## Các thay đổi chính

### 1. CallBackgroundService
- **Vị trí**: `app/src/main/java/com/example/mycall/service/CallBackgroundService.kt`
- **Cải thiện**:
  - Thêm hiển thị thời gian cuộc gọi trong notification
  - Cải thiện logic theo dõi trạng thái cuộc gọi
  - Đảm bảo thông báo chỉ tắt khi cuộc gọi chuyển sang trạng thái `DISCONNECTED`
  - Thêm cập nhật notification cho các trạng thái `CONNECTING`, `ACTIVE`, `HOLDING`

### 2. AndroidManifest.xml
- **Vị trí**: `app/src/main/AndroidManifest.xml`
- **Thêm**:
  - Đăng ký `CallBackgroundService` với `foregroundServiceType="phoneCall"`
  - Đảm bảo service có thể chạy foreground với quyền phù hợp

### 3. CallActivity
- **Vị trí**: `app/src/main/java/com/example/mycall/ui/call/CallActivity.kt`
- **Cải thiện**:
  - Thêm method `startCallBackgroundService()` để khởi động service khi cuộc gọi bắt đầu
  - Cải thiện logic ẩn thông báo chỉ khi cuộc gọi thực sự kết thúc
  - Thêm dừng `CallBackgroundService` khi cuộc gọi kết thúc
  - Cập nhật tất cả các nút kết thúc cuộc gọi để không ẩn thông báo ngay lập tức

## Luồng hoạt động

### Khi cuộc gọi bắt đầu:
1. `CallActivity` được khởi động
2. `startCallBackgroundService()` được gọi
3. `CallBackgroundService` bắt đầu chạy foreground với notification
4. Notification hiển thị thông tin cuộc gọi và thời gian

### Khi cuộc gọi đang diễn ra:
1. Notification tiếp tục hiển thị
2. Thông báo được cập nhật theo trạng thái cuộc gọi (CONNECTING, ACTIVE, HOLDING)
3. Người dùng có thể tương tác với notification để mở lại CallActivity hoặc kết thúc cuộc gọi

### Khi cuộc gọi kết thúc:
1. `CallManager` phát hiện trạng thái `DISCONNECTED`
2. `CallBackgroundService` tự động dừng và ẩn notification
3. `CallActivity` cũng dừng `CallBackgroundService` nếu cần

## Tính năng chính

### Notification cuộc gọi:
- **Tiêu đề**: "Cuộc gọi đang diễn ra"
- **Nội dung**: Tên liên hệ - Số điện thoại
- **Thời gian**: Hiển thị thời gian cuộc gọi đã diễn ra
- **Actions**: Nút "Kết thúc" để kết thúc cuộc gọi
- **Tương tác**: Tap để mở lại CallActivity

### Đặc điểm kỹ thuật:
- **Ongoing notification**: Không thể swipe để xóa
- **High priority**: Hiển thị ở đầu danh sách notification
- **Public visibility**: Hiển thị trên màn hình khóa
- **Auto-cancel**: Tự động ẩn khi cuộc gọi kết thúc

## Lợi ích

1. **Trải nghiệm người dùng tốt hơn**: Thông báo luôn hiển thị khi đang gọi
2. **Truy cập nhanh**: Có thể mở lại giao diện cuộc gọi từ notification
3. **Kiểm soát cuộc gọi**: Có thể kết thúc cuộc gọi trực tiếp từ notification
4. **Thông tin đầy đủ**: Hiển thị thời gian cuộc gọi và thông tin liên hệ
5. **Tự động quản lý**: Thông báo tự động ẩn khi cuộc gọi kết thúc

## Lưu ý kỹ thuật

- Service chạy foreground với type `phoneCall` để đảm bảo không bị kill
- Notification được cập nhật theo trạng thái cuộc gọi thực tế
- Logic ẩn thông báo chỉ dựa trên trạng thái `DISCONNECTED`
- Không ẩn thông báo khi người dùng thoát khỏi CallActivity
- Tương thích với Android 8.0+ với notification channels
