# Back Button Call Handling

## Tổng quan
Đã cải thiện xử lý nút back trong cuộc gọi để cho phép người dùng ẩn màn hình cuộc gọi và quay lại fragment trước đó, trong khi cuộc gọi vẫn tiếp tục chạy với notification.

## Tính năng mới

### 1. Xử lý nút back trong CallActivity
- **Khi nhấn nút back**: Activity bị ẩn và quay lại fragment trước đó
- **Cuộc gọi vẫn tiếp tục**: Không kết thúc cuộc gọi
- **Notification hiển thị**: Thông báo cuộc gọi đang diễn ra vẫn hiển thị
- **Có thể quay lại**: Nhấn vào notification để mở lại màn hình cuộc gọi

### 2. Xử lý nút back trong IncomingCallActivity
- **Khi nhấn nút back**: Từ chối cuộc gọi đến (hợp lý vì chưa trả lời)
- **Cuộc gọi kết thúc**: Cuộc gọi đến bị từ chối
- **Quay lại fragment trước đó**: Activity bị đóng

### 3. Cải thiện notification
- **Thêm nút "Mở cuộc gọi"**: Để mở lại màn hình cuộc gọi
- **Nút "Kết thúc"**: Để kết thúc cuộc gọi từ notification
- **Hiển thị thời gian**: Thời gian cuộc gọi được cập nhật liên tục
- **Priority cao**: Hiển thị trên màn hình khóa

## Luồng hoạt động

### Khi đang trong cuộc gọi đi:
1. **Nhấn nút back**: `CallActivity` bị ẩn, quay lại fragment trước đó
2. **Cuộc gọi tiếp tục**: `CallBackgroundService` duy trì cuộc gọi
3. **Notification hiển thị**: Thông báo cuộc gọi đang diễn ra
4. **Nhấn notification**: Mở lại `CallActivity` với thông tin cuộc gọi

### Khi đang trong cuộc gọi đến:
1. **Nhấn nút back**: Từ chối cuộc gọi đến
2. **Cuộc gọi kết thúc**: Cuộc gọi đến bị từ chối
3. **Quay lại fragment trước đó**: Activity bị đóng

### Khi cuộc gọi kết thúc:
1. **Service tự động dừng**: `CallBackgroundService` dừng
2. **Notification ẩn**: Thông báo cuộc gọi bị ẩn
3. **Activity đóng**: Tất cả activity liên quan được đóng

## Cách sử dụng

### 1. Khi đang trong cuộc gọi đi:
- **Nhấn nút back**: Ẩn màn hình cuộc gọi, quay lại fragment trước đó
- **Cuộc gọi tiếp tục**: Vẫn có thể nghe và nói chuyện
- **Nhấn notification**: Mở lại màn hình cuộc gọi
- **Nhấn "Kết thúc" trong notification**: Kết thúc cuộc gọi

### 2. Khi đang trong cuộc gọi đến:
- **Nhấn nút back**: Từ chối cuộc gọi đến
- **Cuộc gọi kết thúc**: Cuộc gọi đến bị từ chối
- **Quay lại fragment trước đó**: Activity bị đóng

### 3. Để quay lại màn hình cuộc gọi:
- **Nhấn vào notification**: Mở lại màn hình cuộc gọi
- **Nhấn nút "Mở cuộc gọi"**: Mở lại màn hình cuộc gọi
- **Cuộc gọi vẫn tiếp tục**: Không bị gián đoạn

## Lưu ý kỹ thuật

- **CallActivity**: Sử dụng `finish()` để ẩn activity khi nhấn back
- **IncomingCallActivity**: Từ chối cuộc gọi khi nhấn back (hợp lý vì chưa trả lời)
- **CallBackgroundService**: Duy trì cuộc gọi và hiển thị notification
- **Notification**: Có 2 nút action (Kết thúc, Mở cuộc gọi)
- **Lifecycle**: Activity bị đóng nhưng cuộc gọi vẫn tiếp tục

## Kết quả

✅ **Nhấn nút back ẩn màn hình cuộc gọi và quay lại fragment trước đó**
✅ **Cuộc gọi vẫn tiếp tục chạy với notification**
✅ **Có thể quay lại màn hình cuộc gọi từ notification**
✅ **Xử lý khác nhau cho cuộc gọi đi và cuộc gọi đến**
✅ **Notification hiển thị đầy đủ thông tin cuộc gọi**
