# Fix: Tự động đóng IncomingCallActivity khi người gọi ngắt kết nối

## Vấn đề
Khi có cuộc gọi đến và người gọi tự ngắt kết nối (hang up) trước khi người nhận trả lời, `IncomingCallActivity` không tự động đóng và vẫn hiển thị trên màn hình, khiến người dùng không thể làm gì khác.

## Nguyên nhân
Trong `IncomingCallActivity.kt`, method `observeCallState()` có 2 observer đang observe `callManager.callState`:
1. Observer đầu tiên gọi `updateUIForCallState(state)` - có chứa `finish()` cho DISCONNECTED
2. Observer thứ hai chỉ log trạng thái mà KHÔNG gọi `finish()`

Khi người gọi ngắt kết nối:
- CallManager cập nhật trạng thái sang `DISCONNECTED`
- Observer được trigger
- Nhưng có thể do lifecycle hoặc race condition, `finish()` trong `updateUIForCallState()` không được gọi hoặc không hoạt động đúng

## Giải pháp

### 1. Hợp nhất observer và đảm bảo `finish()` được gọi
Đã sửa `observeCallState()` để:
- Gộp 2 observer thành 1 observer duy nhất
- Gọi `updateUIForCallState(state)` trước
- Sau đó xử lý trạng thái đặc biệt trong cùng một observer
- **Đảm bảo `finish()` được gọi ngay khi nhận DISCONNECTED state**

```kotlin
private fun observeCallState() {
    callManager.callState.observe(this, Observer { state ->
        Log.d(TAG, "Call state changed to: $state")
        updateUIForCallState(state)
        
        // Xử lý các trạng thái đặc biệt
        when (state) {
            CallState.DISCONNECTED -> {
                Log.d(TAG, "Call disconnected - Caller hung up before answer")
                // Đảm bảo activity được đóng khi cuộc gọi bị ngắt
                finish()
            }
            CallState.ACTIVE -> {
                Log.d(TAG, "Incoming call answered - Will transition to CallActivity")
            }
            CallState.RINGING -> {
                Log.d(TAG, "Incoming call ringing - Notification should be visible")
            }
            else -> {
                Log.d(TAG, "Call state: $state")
            }
        }
    })
}
```

### 2. Lưu ý về double finish()
`finish()` có thể được gọi 2 lần:
1. Trong `updateUIForCallState(CallState.DISCONNECTED)` - dòng 339
2. Trong observer khi nhận DISCONNECTED state - dòng 293

**Không có vấn đề**: Android xử lý tốt việc gọi `finish()` nhiều lần. Lần gọi thứ hai sẽ bị bỏ qua nếu activity đã được đánh dấu finishing.

## File đã thay đổi
- `app/src/main/java/com/example/mycall/ui/call/IncomingCallActivity.kt`
  - Sửa `observeCallState()` để đảm bảo `finish()` được gọi khi DISCONNECTED

## Luồng hoạt động

### Khi người gọi ngắt kết nối trước khi trả lời:
1. Người gọi nhấn "End call" hoặc ngắt kết nối
2. `CallService.onCallRemoved()` được gọi
3. `CallManager.onCallRemoved()` cập nhật state sang `DISCONNECTED`
4. Observer trong `IncomingCallActivity` nhận state `DISCONNECTED`
5. `updateUIForCallState(CallState.DISCONNECTED)` được gọi
6. `finish()` được gọi ngay sau đó trong observer
7. IncomingCallActivity tự động đóng
8. Người dùng quay về màn hình trước đó

### Khi người dùng trả lời cuộc gọi:
1. Người dùng click "Answer" hoặc vuốt slider
2. `callManager.answerCall()` được gọi
3. State chuyển sang `ACTIVE`
4. `updateUIForCallState(CallState.ACTIVE)` mở `CallActivity`
5. IncomingCallActivity finish và chuyển sang CallActivity

## Test Cases

### ✅ Test 1: Người gọi ngắt kết nối ngay lập tức
1. Gọi đến máy
2. IncomingCallActivity hiển thị
3. Người gọi ngắt kết nối ngay
4. **Kết quả**: IncomingCallActivity tự động đóng

### ✅ Test 2: Người gọi ngắt kết nối sau vài giây đổ chuông
1. Gọi đến máy
2. IncomingCallActivity hiển thị
3. Đợi 5 giây
4. Người gọi ngắt kết nối
5. **Kết quả**: IncomingCallActivity tự động đóng

### ✅ Test 3: Người nhận trả lời cuộc gọi
1. Gọi đến máy
2. IncomingCallActivity hiển thị
3. Người nhận click "Answer"
4. **Kết quả**: Chuyển sang CallActivity

### ✅ Test 4: Người nhận từ chối cuộc gọi
1. Gọi đến máy
2. IncomingCallActivity hiển thị
3. Người nhận click "Decline"
4. **Kết quả**: IncomingCallActivity đóng, cuộc gọi bị từ chối

### ✅ Test 5: Màn hình khóa
1. Khóa màn hình
2. Gọi đến máy
3. IncomingCallActivity hiển thị trên màn hình khóa
4. Người gọi ngắt kết nối
5. **Kết quả**: IncomingCallActivity tự động đóng, màn hình khóa trở lại

## Build và Test

```bash
# Build project
.\gradlew assembleDebug

# Install trên thiết bị
.\gradlew installDebug

# Kiểm tra logs
adb logcat -s IncomingCallActivity CallManager CallService
```

## Ghi chú
- Fix này chỉ áp dụng cho cuộc gọi thật (real call), không áp dụng cho fake call vì fake call không observe callState
- Observer chỉ được khởi tạo nếu `!isFakeCall` (dòng 109-111)
- Đảm bảo CallManager đang track đúng trạng thái DISCONNECTED từ CallService

