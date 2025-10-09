# Cải thiện Logic Thông báo Cuộc gọi Đến

## Vấn đề
Khi có cuộc gọi đến, thông báo hiện tại không rõ ràng và không cho phép người dùng dễ dàng trả lời hoặc từ chối cuộc gọi từ thông báo.

## Giải pháp đã thực hiện

### 1. Tách thông báo cuộc gọi đến và cuộc gọi đang diễn ra
Đã tạo hai loại thông báo riêng biệt trong `CallBackgroundService`:

#### Thông báo cuộc gọi đến (RINGING state)
- **Tiêu đề**: "Cuộc gọi đến"
- **Nội dung**: Tên người gọi hoặc số điện thoại
- **Action buttons**:
  - Nút "Từ chối" - từ chối cuộc gọi
  - Nút "Trả lời" - trả lời cuộc gọi
- **Thuộc tính đặc biệt**:
  - `setOngoing(true)` - Không thể xóa bằng cách vuốt
  - `setAutoCancel(false)` - Không tự động ẩn
  - `setPriority(PRIORITY_MAX)` - Ưu tiên cao nhất
  - `setFullScreenIntent()` - Hiển thị full screen trên màn hình khóa
  - `setDefaults(DEFAULT_ALL)` - Có âm thanh và rung

#### Thông báo cuộc gọi đang diễn ra (ACTIVE state)
- **Tiêu đề**: "Cuộc gọi đang diễn ra"
- **Nội dung**: Tên người gọi và số điện thoại
- **Action buttons**:
  - Nút "Kết thúc" - kết thúc cuộc gọi
  - Nút "Mở cuộc gọi" - mở lại CallActivity
- **Hiển thị thời gian**: Đếm thời gian cuộc gọi

### 2. Thêm các Action mới
Đã thêm hai action mới trong `CallBackgroundService`:

```kotlin
const val ACTION_ANSWER_CALL = "action_answer_call"
const val ACTION_DECLINE_CALL = "action_decline_call"
```

### 3. Xử lý Action từ thông báo
Đã cập nhật `handleNotificationAction()` để xử lý các action:

- **ACTION_ANSWER_CALL**: 
  - Gọi `callManager.answerCall()` để trả lời cuộc gọi
  - Mở IncomingCallActivity với action "action_answer"
  - IncomingCallActivity sẽ tự động chuyển sang CallActivity

- **ACTION_DECLINE_CALL**:
  - Gọi `callManager.rejectCall()` để từ chối cuộc gọi
  - Dừng service và ẩn thông báo

### 4. Cải thiện theo dõi trạng thái cuộc gọi
Đã cập nhật `observeCallState()` để:
- Cập nhật `callState` khi trạng thái cuộc gọi thay đổi
- Tự động chuyển đổi giữa thông báo cuộc gọi đến và cuộc gọi đang diễn ra
- Ẩn thông báo khi cuộc gọi kết thúc (DISCONNECTED)

### 5. Click vào thông báo
Khi người dùng click vào thông báo cuộc gọi đến:
- Mở `IncomingCallActivity` với action "open_from_notification"
- Hiển thị giao diện cuộc gọi đến với các nút trả lời/từ chối
- Full screen intent đảm bảo hiển thị ngay cả khi màn hình bị khóa

## File đã thay đổi

### CallBackgroundService.kt
- Thêm `ACTION_ANSWER_CALL` và `ACTION_DECLINE_CALL`
- Thêm biến `callState` để theo dõi trạng thái cuộc gọi
- Tách `createCallNotification()` thành:
  - `createIncomingCallNotification()` - cho cuộc gọi đến
  - `createActiveCallNotification()` - cho cuộc gọi đang diễn ra
- Cập nhật `handleNotificationAction()` để xử lý các action mới
- Cải thiện `observeCallState()` để cập nhật thông báo theo trạng thái

## Luồng hoạt động

### Khi có cuộc gọi đến:
1. `CallService.onCallAdded()` được gọi
2. CallService mở `IncomingCallActivity`
3. IncomingCallActivity khởi động `CallBackgroundService` với `EXTRA_CALL_STATE = STATE_RINGING`
4. CallBackgroundService tạo thông báo cuộc gọi đến (không thể xóa)
5. Thông báo hiển thị với các nút "Từ chối" và "Trả lời"

### Khi người dùng click "Trả lời" trên thông báo:
1. `ACTION_ANSWER_CALL` được gửi đến CallBackgroundService
2. CallBackgroundService gọi `callManager.answerCall()`
3. Mở IncomingCallActivity với action "action_answer"
4. IncomingCallActivity tự động chuyển sang CallActivity
5. Thông báo được cập nhật thành "Cuộc gọi đang diễn ra"

### Khi người dùng click "Từ chối" trên thông báo:
1. `ACTION_DECLINE_CALL` được gửi đến CallBackgroundService
2. CallBackgroundService gọi `callManager.rejectCall()`
3. Dừng service và ẩn thông báo
4. Cuộc gọi bị từ chối

### Khi người dùng click vào thông báo:
1. Mở IncomingCallActivity với action "open_from_notification"
2. Hiển thị giao diện cuộc gọi đến
3. Người dùng có thể trả lời hoặc từ chối từ giao diện

## Lợi ích
1. **UX tốt hơn**: Người dùng có thể nhanh chóng trả lời/từ chối cuộc gọi từ thông báo
2. **Thông báo rõ ràng**: Phân biệt rõ giữa cuộc gọi đến và cuộc gọi đang diễn ra
3. **Không thể xóa**: Thông báo cuộc gọi đến không thể bị xóa vô tình
4. **Full screen intent**: Hiển thị trên màn hình khóa
5. **Ưu tiên cao**: Thông báo cuộc gọi đến có ưu tiên cao nhất với âm thanh và rung

## Hướng dẫn Test

### Test scenarios cần thực hiện:
1. **Cuộc gọi đến từ số lạ** - kiểm tra hiển thị số điện thoại
   - Gọi đến từ số không có trong danh bạ
   - Kiểm tra thông báo hiển thị số điện thoại
   
2. **Cuộc gọi đến từ contact** - kiểm tra hiển thị tên contact
   - Gọi đến từ số có trong danh bạ
   - Kiểm tra thông báo hiển thị tên contact
   
3. **Click vào thông báo** - kiểm tra mở IncomingCallActivity
   - Có cuộc gọi đến
   - Click vào thông báo
   - Kiểm tra IncomingCallActivity được mở
   
4. **Click "Trả lời" trên thông báo** - kiểm tra trả lời cuộc gọi
   - Có cuộc gọi đến
   - Click nút "Trả lời" trên thông báo
   - Kiểm tra cuộc gọi được trả lời và chuyển sang CallActivity
   
5. **Click "Từ chối" trên thông báo** - kiểm tra từ chối cuộc gọi
   - Có cuộc gọi đến
   - Click nút "Từ chối" trên thông báo
   - Kiểm tra cuộc gọi bị từ chối và thông báo biến mất
   
6. **Thông báo không thể xóa** - kiểm tra không thể vuốt xóa
   - Có cuộc gọi đến
   - Thử vuốt xóa thông báo
   - Kiểm tra thông báo không bị xóa
   
7. **Thông báo tự động chuyển** - kiểm tra chuyển đổi thông báo
   - Có cuộc gọi đến
   - Trả lời cuộc gọi
   - Kiểm tra thông báo chuyển từ "Cuộc gọi đến" sang "Cuộc gọi đang diễn ra"
   
8. **Thông báo tự động ẩn** - kiểm tra ẩn khi kết thúc
   - Có cuộc gọi đang diễn ra
   - Kết thúc cuộc gọi
   - Kiểm tra thông báo tự động biến mất

### Các trường hợp đặc biệt:
- Cuộc gọi đến khi màn hình bị khóa
- Cuộc gọi đến khi ứng dụng đang chạy
- Cuộc gọi đến khi ứng dụng bị đóng hoàn toàn
- Nhiều cuộc gọi đến liên tiếp

### Chạy test:
```bash
# Build và cài đặt ứng dụng
.\gradlew assembleDebug
.\gradlew installDebug

# Hoặc chạy từ Android Studio
# Run > Run 'app'
```

### Kiểm tra logs:
```bash
adb logcat -s CallBackgroundService IncomingCallActivity CallManager
```

