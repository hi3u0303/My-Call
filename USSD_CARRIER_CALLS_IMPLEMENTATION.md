# USSD Carrier Calls Implementation

## Tổng Quan

Hệ thống gọi điện đã được cập nhật để hỗ trợ các cuộc gọi USSD đến nhà mạng (ví dụ: kiểm tra số dư, đăng ký gói cước, v.v.).

## Vấn Đề

Từ Android 8 (Oreo) trở đi, Google hạn chế việc thực thi USSD từ code vì lý do bảo mật. Không thể gửi trực tiếp `*101#` qua `Intent.ACTION_CALL` nếu không đúng định dạng.

## Giải Pháp

### 1. Encoding USSD Codes

Các ký tự đặc biệt trong USSD code cần được encode trước khi gọi:
- `*` → `%2A`
- `#` → `%23`

Ví dụ:
- `*101#` → `%2A101%23`
- `*100#` → `%2A100%23`

### 2. Detection USSD Codes

Hệ thống tự động detect USSD codes dựa trên pattern:
- Bắt đầu bằng `*`
- Kết thúc bằng `#`
- Chứa các ký tự: `0-9`, `*`, `#`

Pattern regex: `^\\*[0-9*#]+#$`

### 3. Bypass Call Blocking

USSD codes luôn được phép thực hiện và bypass tất cả các kiểm tra chặn cuộc gọi:
- ✅ Không bị chặn bởi Block Callers
- ✅ Không bị chặn bởi hệ thống Android
- ✅ Không bị chặn bởi nhà mạng

### 4. Multi-SIM Support

Khi thiết bị có 2 SIM:
- Hệ thống sử dụng `TelecomManager` và `PhoneAccountHandle` để chọn SIM cụ thể
- SIM được chọn từ `SIMSelectionDialog` hoặc SIM mặc định
- USSD code sẽ được thực thi trên SIM đã chọn

## Các Thay Đổi Code

### 1. CallOutgoingManager.kt

#### Thêm Functions:

```kotlin
private fun isUssdCode(phoneNumber: String): Boolean
```
- Kiểm tra xem số điện thoại có phải USSD code không

```kotlin
private fun encodeUssdCode(ussdCode: String): String
```
- Encode USSD code để hỗ trợ Android 8+

```kotlin
fun getCommonUssdCodes(): List<UssdCodeInfo>
```
- Lấy danh sách USSD code phổ biến của các nhà mạng Việt Nam

#### Cập Nhật makeOutgoingCall():

```kotlin
// Kiểm tra xem có phải USSD code không
val isUssdCode = isUssdCode(phoneNumber)

// Chỉ kiểm tra số bị chặn nếu KHÔNG phải USSD code
if (!isUssdCode && isNumberBlocked(phoneNumber)) {
    // Block call
}

// Encode USSD code nếu cần
val encodedNumber = if (isUssdCode) {
    encodeUssdCode(phoneNumber)
} else {
    phoneNumber
}
```

### 2. CallScreeningHelper.kt

#### Thêm Function:

```kotlin
fun isUssdCode(phoneNumber: String): Boolean
```
- Kiểm tra USSD code

#### Cập Nhật isBlockedNumber():

```kotlin
// USSD codes luôn được phép
if (isUssdCode(phoneNumber)) {
    return false
}
```

#### Cập Nhật Data Classes:

```kotlin
data class NumberInfo(
    // ... existing fields ...
    val isUssdCode: Boolean
)

data class NumberInfoWithSIM(
    // ... existing fields ...
    val isUssdCode: Boolean,
    val simAccount: SIMAccount?,
    val blockingMethod: String
)
```

### 3. CallScreeningService.kt

#### Cập Nhật onScreenCall():

```kotlin
// Kiểm tra USSD code - luôn cho phép
if (numberInfo.isUssdCode) {
    Log.d(TAG, "✅ USSD CODE - ALLOWING CALL: $phoneNumber")
    allowCall(callDetails, phoneNumber, callerDisplayName)
    return
}
```

## USSD Codes Phổ Biến Việt Nam

### Viettel
- `*101#` - Kiểm tra số dư tài khoản chính
- `*102#` - Kiểm tra thông tin thuê bao
- `*100#` - Quản lý dịch vụ 3G/4G
- `*098#` - Nạp thẻ cào

### Vinaphone
- `*101#` - Kiểm tra số dư
- `*100#` - Quản lý dịch vụ
- `*102#` - Kiểm tra thông tin thuê bao

### Mobifone
- `*101#` - Kiểm tra số dư
- `*100#` - Quản lý dịch vụ
- `*999#` - Tra cứu thông tin

### Vietnamobile
- `*101#` - Kiểm tra số dư
- `*100#` - Quản lý dịch vụ

## Cách Sử Dụng

### 1. Từ Keypad Fragment

Người dùng có thể nhập USSD code trực tiếp từ keypad:

```
Nhập: *101#
Nhấn nút gọi → Hệ thống tự động detect và encode
```

### 2. Programmatically

```kotlin
val callOutgoingManager = CallOutgoingManager(context)

// Gọi với SIM cụ thể
val simAccount = simHelper.getDefaultSIMForCall()
callOutgoingManager.makeOutgoingCall(
    phoneNumber = "*101#",
    simAccount = simAccount
)

// Gọi với SIM mặc định
callOutgoingManager.makeOutgoingCall("*101#")
```

### 3. Lấy Danh Sách USSD Codes

```kotlin
val ussdCodes = callOutgoingManager.getCommonUssdCodes()
ussdCodes.forEach { code ->
    println("${code.code} - ${code.description} (${code.carrier})")
}
```

## Testing

### Test Cases

1. **Test USSD Detection**
   ```kotlin
   assertTrue(isUssdCode("*101#"))
   assertTrue(isUssdCode("*100#"))
   assertFalse(isUssdCode("0123456789"))
   ```

2. **Test USSD Encoding**
   ```kotlin
   assertEquals("%2A101%23", encodeUssdCode("*101#"))
   assertEquals("%2A100%23", encodeUssdCode("*100#"))
   ```

3. **Test USSD Bypass Blocking**
   ```kotlin
   // Thêm *101# vào blocked numbers
   callScreeningHelper.addBlockedNumber("*101#")
   
   // USSD code vẫn được phép
   assertFalse(callScreeningHelper.isBlockedNumber("*101#"))
   ```

4. **Test Multi-SIM USSD**
   ```kotlin
   // Gọi *101# qua SIM 1
   callOutgoingManager.makeOutgoingCall("*101#", simAccount = sim1)
   
   // Gọi *101# qua SIM 2
   callOutgoingManager.makeOutgoingCall("*101#", simAccount = sim2)
   ```

## Logs

Khi thực hiện cuộc gọi USSD, logs sẽ hiển thị:

```
CallOutgoingManager: Making outgoing call to: *101#
CallOutgoingManager: Detected USSD code: *101#
CallOutgoingManager: Original number: *101#
CallOutgoingManager: Encoded number: %2A101%23
CallOutgoingManager: Is USSD code: true
CallScreeningHelper: ✅ USSD code detected - ALWAYS ALLOW: *101#
CallScreeningService: ✅ USSD CODE - ALLOWING CALL: *101#
CallOutgoingManager: Outgoing call initiated successfully
```

## Lưu Ý

1. **Android Version Requirements**
   - USSD encoding được áp dụng cho tất cả Android versions
   - Encoding đặc biệt quan trọng từ Android 8+ (Oreo)

2. **Security**
   - USSD codes luôn bypass call blocking vì chúng là cuộc gọi hợp lệ đến nhà mạng
   - Không lưu USSD codes vào lịch sử SIM selection

3. **UI/UX**
   - USSD codes nên được hiển thị trong một section riêng trong keypad
   - Có thể thêm quick shortcuts cho các USSD codes phổ biến

4. **Multi-SIM**
   - Khi gọi USSD với multi-SIM, đảm bảo SIM đúng được chọn
   - Hiển thị tên SIM trong confirmation dialog nếu có

## Future Enhancements

1. **USSD Response Handling**
   - Hiển thị kết quả USSD trong một dialog hoặc activity riêng
   - Parse và format kết quả USSD cho dễ đọc

2. **USSD Shortcuts**
   - Thêm quick access buttons cho các USSD codes phổ biến
   - Lưu USSD codes yêu thích

3. **Carrier Detection**
   - Tự động detect nhà mạng dựa trên SIM
   - Hiển thị USSD codes phù hợp với nhà mạng

4. **USSD History**
   - Lưu lịch sử các USSD codes đã gọi
   - Hiển thị kết quả USSD trước đó

## References

- Android TelecomManager Documentation
- Android USSD Handling Best Practices
- Vietnamese Carrier USSD Codes

