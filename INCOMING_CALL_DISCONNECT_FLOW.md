# Tổng hợp Logic: Người gọi ngắt kết nối trước khi trả lời

## Tổng quan
Tài liệu này mô tả toàn bộ luồng xử lý khi có cuộc gọi đến và người gọi tự ngắt kết nối (hang up) trước khi người nhận trả lời.

## Các components liên quan

### 1. CallService (InCallService)
- Nhận sự kiện cuộc gọi từ Android Telecom
- Quản lý callback của cuộc gọi
- Thông báo cho CallManager

### 2. CallManager (Singleton)
- Quản lý trạng thái cuộc gọi toàn cục
- Publish trạng thái qua LiveData
- Các Activity/Service observe trạng thái này

### 3. IncomingCallActivity
- Hiển thị UI cuộc gọi đến
- Observe callState từ CallManager
- Tự động finish() khi DISCONNECTED

### 4. CallBackgroundService (Foreground Service)
- Hiển thị notification cuộc gọi đến
- Observe callState từ CallManager
- Tự động stopSelf() khi DISCONNECTED

## Luồng xử lý chi tiết

### Bước 1: Cuộc gọi đến
```
Người gọi → Telecom Framework → CallService.onCallAdded()
```

**CallService.onCallAdded():**
```kotlin
override fun onCallAdded(call: Call) {
    currentCall = call
    call.registerCallback(callCallback)  // Đăng ký callback
    callManager.onCallAdded(call)        // Thông báo CallManager
    openCallActivity(call)               // Mở IncomingCallActivity
}
```

**CallManager.onCallAdded():**
```kotlin
fun onCallAdded(call: Call) {
    _currentCall.value = call
    updateCallState(call.details.state)  // state = STATE_RINGING
    registerCallbacks(call)              // Đăng ký callback
}
```

**Kết quả:**
- IncomingCallActivity được mở
- UI hiển thị thông tin người gọi
- CallBackgroundService khởi động
- Notification "Cuộc gọi đến" hiển thị (không thể xóa)

### Bước 2: Người gọi ngắt kết nối

Có 2 luồng xử lý song song:

#### Luồng A: Callback onStateChanged()
```
Android Telecom → Call.Callback.onStateChanged(STATE_DISCONNECTED)
```

**CallService.callCallback:**
```kotlin
override fun onStateChanged(call: Call, state: Int) {
    Log.d(TAG, "Call state changed: $state")  // STATE_DISCONNECTED
    // Không làm gì thêm, chỉ log
}
```

**CallManager callback (đã đăng ký trong registerCallbacks):**
```kotlin
call.registerCallback(object : Call.Callback() {
    override fun onStateChanged(call: Call, state: Int) {
        updateCallState(state)  // Cập nhật sang DISCONNECTED
    }
})
```

**CallManager.updateCallState():**
```kotlin
private fun updateCallState(state: Int) {
    val callState = when (state) {
        Call.STATE_DISCONNECTED -> CallState.DISCONNECTED
        // ...
    }
    _callState.value = callState  // Publish DISCONNECTED qua LiveData
}
```

#### Luồng B: Callback onCallRemoved()
```
Android Telecom → CallService.onCallRemoved()
```

**CallService.onCallRemoved():**
```kotlin
override fun onCallRemoved(call: Call) {
    call.unregisterCallback(callCallback)
    callManager.onCallRemoved(call)  // Thông báo CallManager
    currentCall = null
}
```

**CallManager.onCallRemoved():**
```kotlin
fun onCallRemoved(call: Call) {
    if (_currentCall.value == call) {
        _currentCall.value = null
        // Đảm bảo state là DISCONNECTED để Activities/Services cleanup đúng
        if (_callState.value != CallState.DISCONNECTED) {
            _callState.value = CallState.DISCONNECTED
        }
    }
}
```

**Lưu ý quan trọng:**
- Luồng A thường xảy ra trước (onStateChanged → DISCONNECTED)
- Luồng B xảy ra sau (onCallRemoved)
- `onCallRemoved()` kiểm tra nếu state chưa phải DISCONNECTED thì set lại
- Đảm bảo Activities/Services luôn nhận được DISCONNECTED state

### Bước 3: Activities/Services cleanup

#### IncomingCallActivity cleanup:
```kotlin
private fun observeCallState() {
    callManager.callState.observe(this, Observer { state ->
        updateUIForCallState(state)
        
        when (state) {
            CallState.DISCONNECTED -> {
                Log.d(TAG, "Call disconnected - Caller hung up before answer")
                finish()  // Đóng activity
            }
        }
    })
}
```

**Kết quả:**
- UI IncomingCallActivity tự động đóng
- Người dùng quay về màn hình trước đó
- WakeLock được giải phóng (trong onDestroy)

#### CallBackgroundService cleanup:
```kotlin
private fun observeCallState() {
    callManager.callState.observeForever { state ->
        when (state) {
            CallState.DISCONNECTED -> {
                Log.d(TAG, "Call disconnected - Stopping service")
                stopForeground(STOP_FOREGROUND_REMOVE)  // Ẩn notification
                stopSelf()                              // Dừng service
            }
        }
    }
}
```

**Kết quả:**
- Notification "Cuộc gọi đến" tự động biến mất
- Service dừng hoạt động
- Giải phóng tài nguyên

## Sơ đồ luồng

```
┌──────────────┐
│ Người gọi    │
│ ngắt kết nối │
└──────┬───────┘
       │
       ▼
┌─────────────────────────────────────────────────────┐
│        Android Telecom Framework                     │
└──────┬──────────────────────────────────────┬───────┘
       │                                       │
       ▼                                       ▼
┌──────────────────────┐          ┌────────────────────┐
│ onStateChanged()     │          │ onCallRemoved()    │
│ STATE_DISCONNECTED   │          │                    │
└──────┬───────────────┘          └────────┬───────────┘
       │                                    │
       ▼                                    ▼
┌──────────────────────────────────────────────────────┐
│              CallManager                              │
│   updateCallState(DISCONNECTED)                       │
│   _callState.value = CallState.DISCONNECTED          │
└──────┬───────────────────────────────────────┬───────┘
       │                                        │
       │ LiveData observe                       │
       │                                        │
   ┌───▼──────────────────┐        ┌──────────▼──────────┐
   │ IncomingCallActivity │        │ CallBackgroundService│
   │                      │        │                      │
   │ observe DISCONNECTED │        │ observe DISCONNECTED │
   │ → finish()           │        │ → stopForeground()   │
   │                      │        │ → stopSelf()         │
   └──────────────────────┘        └──────────────────────┘
           │                                    │
           ▼                                    ▼
   ┌──────────────┐                  ┌─────────────────┐
   │ UI đóng      │                  │ Notification    │
   │ Quay về màn  │                  │ biến mất        │
   │ hình trước   │                  │                 │
   └──────────────┘                  └─────────────────┘
```

## Fix đã thực hiện

### 1. IncomingCallActivity (INCOMING_CALL_AUTO_CLOSE_FIX.md)
**Vấn đề:** Activity không tự động đóng khi người gọi ngắt kết nối

**Nguyên nhân:** Có 2 observer riêng biệt, observer thứ 2 chỉ log mà không gọi finish()

**Giải pháp:** Gộp thành 1 observer và đảm bảo finish() được gọi khi DISCONNECTED

```kotlin
private fun observeCallState() {
    callManager.callState.observe(this, Observer { state ->
        updateUIForCallState(state)
        when (state) {
            CallState.DISCONNECTED -> finish()  // Đảm bảo đóng
        }
    })
}
```

### 2. CallManager
**Vấn đề:** `onCallRemoved()` set state sang IDLE thay vì DISCONNECTED

**Nguyên nhân:** Logic cũ không đồng nhất với Activities/Services đang expect DISCONNECTED

**Giải pháp:** Đảm bảo state luôn là DISCONNECTED khi cuộc gọi bị xóa

```kotlin
fun onCallRemoved(call: Call) {
    if (_currentCall.value == call) {
        _currentCall.value = null
        if (_callState.value != CallState.DISCONNECTED) {
            _callState.value = CallState.DISCONNECTED
        }
    }
}
```

### 3. CallBackgroundService (INCOMING_CALL_NOTIFICATION_FIX.md)
**Vấn đề:** Notification không phù hợp cho cuộc gọi đến

**Giải pháp:** 
- Tạo notification riêng cho cuộc gọi đến (RINGING)
- Có nút "Trả lời" và "Từ chối"
- Không thể xóa (setOngoing=true)
- Tự động ẩn khi DISCONNECTED

## Test cases

### ✅ Test 1: Người gọi ngắt kết nối ngay lập tức
**Các bước:**
1. Gọi đến máy
2. Người gọi ngắt kết nối ngay (< 1 giây)

**Kết quả mong đợi:**
- IncomingCallActivity hiển thị rất ngắn rồi tự động đóng
- Notification biến mất
- Không còn WakeLock
- Logs:
  ```
  IncomingCallActivity: Call state changed to: DISCONNECTED
  IncomingCallActivity: Call disconnected - Caller hung up before answer
  CallBackgroundService: Call disconnected - Stopping service
  ```

### ✅ Test 2: Người gọi ngắt kết nối sau vài giây
**Các bước:**
1. Gọi đến máy
2. IncomingCallActivity hiển thị đầy đủ
3. Notification "Cuộc gọi đến" hiển thị
4. Đợi 5-10 giây
5. Người gọi ngắt kết nối

**Kết quả mong đợi:**
- IncomingCallActivity tự động đóng ngay
- Notification biến mất
- Quay về màn hình trước đó
- Không bị "kẹt" ở UI cuộc gọi đến

### ✅ Test 3: Từ màn hình khóa
**Các bước:**
1. Khóa màn hình
2. Gọi đến máy
3. IncomingCallActivity hiển thị trên lock screen
4. Người gọi ngắt kết nối

**Kết quả mong đợi:**
- IncomingCallActivity tự động đóng
- Màn hình khóa trở lại
- WakeLock được giải phóng

### ✅ Test 4: Khi ứng dụng đang chạy
**Các bước:**
1. Mở ứng dụng (ContactsFragment)
2. Gọi đến máy
3. IncomingCallActivity mở lên
4. Người gọi ngắt kết nối

**Kết quả mong đợi:**
- IncomingCallActivity tự động đóng
- Quay về ContactsFragment
- Ứng dụng vẫn hoạt động bình thường

### ✅ Test 5: Khi ứng dụng bị đóng hoàn toàn
**Các bước:**
1. Đóng hoàn toàn ứng dụng (swipe away)
2. Gọi đến máy
3. IncomingCallActivity mở lên
4. Notification hiển thị
5. Người gọi ngắt kết nối

**Kết quả mong đợi:**
- IncomingCallActivity tự động đóng
- Notification biến mất
- Quay về Home screen
- Service dừng hoàn toàn

### ✅ Test 6: Click vào notification rồi người gọi ngắt
**Các bước:**
1. Gọi đến máy
2. IncomingCallActivity hiển thị
3. Nhấn Home (activity vào background)
4. Notification vẫn hiển thị
5. Click vào notification
6. IncomingCallActivity hiển thị lại
7. Người gọi ngắt kết nối

**Kết quả mong đợi:**
- IncomingCallActivity tự động đóng
- Notification biến mất

## Kiểm tra logs

Để debug và kiểm tra luồng hoạt động:

```bash
# Lọc logs các component chính
adb logcat -s CallService CallManager IncomingCallActivity CallBackgroundService

# Hoặc chi tiết hơn
adb logcat | grep -E "CallService|CallManager|IncomingCallActivity|CallBackgroundService"
```

**Logs mẫu khi người gọi ngắt kết nối:**

```
CallService: Call state changed: 7  (STATE_DISCONNECTED = 7)
CallService: Call disconnected
CallManager: Call state changed to: DISCONNECTED
IncomingCallActivity: Call state changed to: DISCONNECTED
IncomingCallActivity: Call disconnected - Caller hung up before answer
IncomingCallActivity: WakeLock released
IncomingCallActivity: IncomingCallActivity destroyed
CallBackgroundService: Call disconnected - Stopping service
CallService: Call removed: tel:+84123456789
```

## Files đã thay đổi

1. **app/src/main/java/com/example/mycall/ui/call/IncomingCallActivity.kt**
   - Sửa `observeCallState()` để đảm bảo finish() khi DISCONNECTED

2. **app/src/main/java/com/example/mycall/call/CallManager.kt**
   - Sửa `onCallRemoved()` để đảm bảo state là DISCONNECTED

3. **app/src/main/java/com/example/mycall/service/CallBackgroundService.kt**
   - Tạo notification riêng cho cuộc gọi đến
   - Xử lý DISCONNECTED để stopSelf()

## Build và Install

```bash
# Clean build
.\gradlew clean

# Build debug APK
.\gradlew assembleDebug

# Install lên thiết bị
.\gradlew installDebug

# Hoặc build và install trong một lệnh
.\gradlew installDebug
```

## Kết luận

Sau khi fix, toàn bộ luồng xử lý khi người gọi ngắt kết nối trước khi trả lời đã hoạt động đúng:

✅ **UI (IncomingCallActivity):** Tự động đóng ngay khi nhận DISCONNECTED  
✅ **Notification:** Tự động biến mất  
✅ **Service:** Tự động dừng và giải phóng tài nguyên  
✅ **State management:** CallManager đảm bảo state đồng nhất  
✅ **No memory leaks:** WakeLock được giải phóng đúng cách  

Người dùng sẽ có trải nghiệm mượt mà, không bị "kẹt" ở màn hình cuộc gọi đến khi người gọi tự ngắt kết nối.

