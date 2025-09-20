# Hệ thống xử lý cuộc gọi đi và đến - MyCall App

## Tổng quan
Hệ thống đã được thiết kế để xử lý đầy đủ logic cuộc gọi đi và đến với các tính năng:
- Lọc cuộc gọi đến (Call Screening)
- Quản lý cuộc gọi đi và đến
- Hỗ trợ Dual SIM
- Quản lý Audio Route (Speaker, Bluetooth, Headset, etc.)
- Thông báo cuộc gọi

## Các thành phần chính

### 1. CallScreeningService
**File**: `app/src/main/java/com/example/mycall/call/CallScreeningService.kt`
- **Chức năng**: Lọc và xử lý cuộc gọi đến
- **Logic**: 
  - Kiểm tra số bị chặn (blocked numbers)
  - Kiểm tra số spam
  - Cho phép/từ chối cuộc gọi
  - Hiển thị thông báo cuộc gọi đến

### 2. CallService (InCallService)
**File**: `app/src/main/java/com/example/mycall/call/CallService.kt`
- **Chức năng**: Xử lý cuộc gọi đi và đến
- **Logic**:
  - Phân biệt cuộc gọi đến (RINGING) và cuộc gọi đi (DIALING/CONNECTING)
  - Hiển thị CallActivity tương ứng
  - Quản lý audio state
  - Hiển thị thông báo

### 3. CallOutgoingManager
**File**: `app/src/main/java/com/example/mycall/call/CallOutgoingManager.kt`
- **Chức năng**: Quản lý cuộc gọi đi
- **Logic**:
  - Kiểm tra quyền và default dialer
  - Thực hiện cuộc gọi qua TelecomManager
  - Hỗ trợ chọn SIM
  - Hiển thị thông báo cuộc gọi đi

### 4. AudioRouteManager
**File**: `app/src/main/java/com/example/mycall/call/AudioRouteManager.kt`
- **Chức năng**: Quản lý audio route trong cuộc gọi
- **Tính năng**:
  - Chuyển đổi giữa Speaker/Earpiece/Bluetooth/Headset
  - Quản lý trạng thái mute
  - Cập nhật UI theo audio route

### 5. AudioRoute Enum
**File**: `app/src/main/java/com/example/mycall/call/AudioRoute.kt`
- **Chức năng**: Định nghĩa các loại audio route
- **Các route hỗ trợ**:
  - SPEAKER (Loa ngoài)
  - EARPIECE (Tai nghe)
  - BLUETOOTH (Bluetooth)
  - WIRED_HEADSET (Tai nghe có dây)
  - WIRED_OR_EARPIECE (Tai nghe có dây hoặc tai nghe)

## Luồng xử lý cuộc gọi

### Cuộc gọi đi (Outgoing Call)
1. **Khởi tạo**: Người dùng nhập số hoặc chọn contact từ UI
2. **Xác nhận**: Hiển thị dialog xác nhận (nếu được cấu hình)
3. **Kiểm tra quyền**: Kiểm tra default dialer và permissions
4. **Chọn SIM**: Hiển thị dialog chọn SIM nếu có nhiều SIM
5. **Thực hiện cuộc gọi**: Gọi `telecomManager.placeCall()`
6. **Quản lý cuộc gọi**: CallService và CallManager xử lý trạng thái
7. **Hiển thị UI**: CallActivity hiển thị giao diện cuộc gọi
8. **Kết thúc**: Người dùng kết thúc cuộc gọi hoặc cuộc gọi tự động kết thúc

### Cuộc gọi đến (Incoming Call)
1. **Lọc cuộc gọi**: CallScreeningService kiểm tra và lọc cuộc gọi đến
2. **Quản lý cuộc gọi**: CallService nhận cuộc gọi và quyết định hiển thị UI
3. **Hiển thị giao diện**: CallActivity hiển thị UI cuộc gọi đến hoặc notification
4. **Xử lý phản hồi**: Người dùng Accept/Reject thông qua UI hoặc notification
5. **Kết nối cuộc gọi**: CallManager thực hiện accept() và chuyển sang trạng thái ACTIVE
6. **Quản lý cuộc gọi**: CallActivity chuyển sang giao diện cuộc gọi đang diễn ra

## Cập nhật UI Components

### CallActivity
- Tích hợp AudioRouteManager
- Hiển thị trạng thái audio route
- Xử lý cuộc gọi đi và đến

### KeypadFragment
- Sử dụng CallOutgoingManager
- Hỗ trợ chọn SIM
- Kiểm tra quyền và default dialer

## AndroidManifest.xml
- Thêm CallScreeningService với permission `BIND_SCREENING_SERVICE`
- Intent filter cho `android.telecom.CallScreeningService`

## String Resources
- Thêm các string cho audio route (tiếng Việt)

## Lợi ích của kiến trúc này
1. **Tách biệt trách nhiệm**: Mỗi class có một trách nhiệm cụ thể
2. **Dễ bảo trì**: Code được tổ chức rõ ràng, dễ sửa lỗi
3. **Mở rộng**: Dễ dàng thêm tính năng mới
4. **Test**: Có thể test từng component riêng biệt
5. **Reusable**: Các component có thể tái sử dụng

## Cách sử dụng
1. Đảm bảo app được đặt làm default dialer
2. Cấp quyền CALL_PHONE và READ_PHONE_STATE
3. Sử dụng KeypadFragment để thực hiện cuộc gọi đi
4. CallScreeningService sẽ tự động xử lý cuộc gọi đến
5. CallActivity sẽ hiển thị UI cuộc gọi
6. AudioRouteManager quản lý audio route trong cuộc gọi
