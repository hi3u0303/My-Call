# Fake Call Contact Selection Update

## Tổng quan
Đã cập nhật logic của `card_contact_selection` trong chức năng Fake Call để cung cấp trải nghiệm người dùng tốt hơn với các tùy chọn nhập liệu linh hoạt.

## Thay đổi chính

### 1. Layout Updates

#### a. `activity_fake_call.xml`
- **Thay đổi**: Chuyển `card_contact_selection` từ card chứa Spinner thành card có thể click
- **Tính năng mới**: 
  - Card hiển thị thông tin hướng dẫn "Tap to choose contact or enter manually"
  - Icon trực quan để người dùng biết có thể click
  - Hiệu ứng ripple khi click

#### b. Các Dialog Layout mới

##### `dialog_contact_method_selection.xml`
- Dialog cho phép người dùng chọn giữa 2 phương thức:
  1. **Enter Phone Manually**: Nhập số điện thoại thủ công
  2. **Choose From Contacts**: Chọn từ danh bạ

##### `dialog_manual_phone_input.xml`
- Dialog cho phép người dùng:
  - Nhập tên contact
  - Nhập số điện thoại
  - Chọn ảnh avatar từ thư viện
- Preview avatar được hiển thị ngay sau khi chọn

##### `dialog_contact_picker.xml`
- Dialog hiển thị danh sách contacts
- Sử dụng Spinner với custom adapter để hiển thị đẹp
- Button Confirm/Cancel để xác nhận lựa chọn

### 2. FakeCallActivity.kt Updates

#### Thêm các biến mới:
```kotlin
private var selectedAvatarUri: Uri? = null
private var selectedAvatarBitmap: Bitmap? = null
private var currentAvatarPreview: ImageView? = null
```

#### Các method mới:

1. **showContactMethodDialog()**
   - Hiển thị dialog chọn phương thức
   - Xử lý click vào 2 options

2. **showManualInputDialog()**
   - Hiển thị dialog nhập thủ công
   - Validate input (tên và số điện thoại)
   - Tạo Contact giả với thông tin đã nhập
   - Hỗ trợ chọn avatar tùy chỉnh

3. **showContactPickerDialog()**
   - Hiển thị dialog chọn từ danh bạ
   - Sử dụng ContactSpinnerAdapter có sẵn
   - Confirm selection trước khi áp dụng

4. **checkPermissionAndPickImage()**
   - Kiểm tra permission READ_MEDIA_IMAGES (Android 13+) hoặc READ_EXTERNAL_STORAGE
   - Request permission nếu chưa có
   - Mở image picker

5. **openImagePicker()**
   - Mở thư viện ảnh để chọn avatar

6. **handleSelectedImage(uri: Uri)**
   - Xử lý ảnh đã chọn
   - Convert sang Bitmap
   - Cập nhật preview trong dialog

7. **onRequestPermissionsResult()**
   - Xử lý kết quả request permission
   - Mở image picker nếu permission được granted

8. **updateContactInfo()**
   - Cập nhật hiển thị thông tin contact đã chọn
   - Hỗ trợ hiển thị avatar tùy chỉnh hoặc avatar từ contact

#### Activity Result Launcher:
```kotlin
private val imagePickerLauncher = registerForActivityResult(
    ActivityResultContracts.StartActivityForResult()
) { result ->
    if (result.resultCode == Activity.RESULT_OK) {
        result.data?.data?.let { uri ->
            handleSelectedImage(uri)
        }
    }
}
```

### 3. Drawable Resources

Đã tạo các icon mới:
- `ic_image.xml` - Icon cho chọn ảnh
- `ic_dialpad.xml` - Icon cho dialpad
- `ic_next.xml` - Icon mũi tên tiếp theo

### 4. Permissions

AndroidManifest đã có đầy đủ permissions cần thiết:
- `READ_EXTERNAL_STORAGE` (Android 12 và thấp hơn)
- `READ_MEDIA_IMAGES` (Android 13+)

## Flow hoạt động

```
1. Người dùng click vào card_contact_selection
   ↓
2. Hiển thị dialog_contact_method_selection
   ↓
3a. Chọn "Enter Phone Manually"
    → Hiển thị dialog_manual_phone_input
    → Nhập tên, số điện thoại
    → (Tùy chọn) Chọn avatar từ thư viện
    → Confirm → Tạo contact giả
    
3b. Chọn "Choose From Contacts"
    → Hiển thị dialog_contact_picker
    → Chọn contact từ spinner
    → Confirm → Sử dụng contact đã chọn
    ↓
4. Hiển thị thông tin contact trong card_phone_number_display
   ↓
5. Người dùng có thể bắt đầu fake call
```

## Đặc điểm nổi bật

### 1. Tách biệt hoàn toàn
- Tất cả xử lý chỉ trong package `fake`
- Không ảnh hưởng đến các chức năng khác của app
- Sử dụng Contact object riêng, có thể là contact giả

### 2. UX/UI thân thiện
- Dialog hiện đại với Material Design 3
- Animation và ripple effects
- Sound và vibration feedback
- Preview ảnh ngay lập tức

### 3. Linh hoạt
- Người dùng có thể nhập số bất kỳ (không cần có trong danh bạ)
- Có thể chọn ảnh bất kỳ làm avatar
- Có thể chọn từ danh bạ nếu muốn

### 4. Permission handling đúng chuẩn
- Kiểm tra version Android để request đúng permission
- Graceful handling khi permission bị deny
- Toast thông báo rõ ràng

## Testing checklist

- [ ] Click vào card_contact_selection hiển thị dialog
- [ ] Chọn "Enter Phone Manually" mở dialog nhập thủ công
- [ ] Nhập tên và số điện thoại, tạo fake call thành công
- [ ] Chọn avatar từ thư viện
- [ ] Avatar hiển thị đúng trong preview
- [ ] Chọn "Choose From Contacts" mở dialog chọn contact
- [ ] Chọn contact từ danh bạ thành công
- [ ] Card hiển thị đúng thông tin contact đã chọn
- [ ] Có thể bắt đầu fake call với contact đã chọn
- [ ] Permission request hoạt động đúng
- [ ] Sound và vibration phản hồi tốt

## Lưu ý quan trọng

1. **Avatar tùy chỉnh**: Khi người dùng chọn avatar từ thư viện trong manual input, avatar này sẽ được ưu tiên hiển thị thay vì avatar mặc định.

2. **Contact ID giả**: Contact được tạo từ manual input có ID = "-1" để phân biệt với contact thật.

3. **Memory management**: Bitmap được lưu trong memory, cần cleanup khi không dùng nữa (đã xử lý trong lifecycle).

4. **Thread safety**: Image loading từ URI có thể throw IOException, đã được handle đúng cách.

## Kết luận

Tính năng đã được implement hoàn chỉnh với:
- ✅ 3 dialog layouts mới
- ✅ Logic xử lý đầy đủ trong FakeCallActivity
- ✅ Image picker với permission handling
- ✅ UI/UX thân thiện
- ✅ Không ảnh hưởng đến các chức năng khác
- ✅ No linter errors

Người dùng giờ có thể thoải mái tạo fake call với bất kỳ số điện thoại nào, kèm avatar tùy chỉnh hoặc chọn từ danh bạ có sẵn.

