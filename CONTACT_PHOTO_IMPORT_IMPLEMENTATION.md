# Contact Photo Import Implementation

## Tổng Quan
Đã implement chức năng import ảnh từ thư viện cho Contact Photo & Poster trong `ContactDetailActivity`. Khi người dùng click vào card, ứng dụng sẽ:
1. Xin quyền truy cập thư viện ảnh
2. Mở thư viện để chọn ảnh
3. Tự động crop và resize ảnh về kích thước phù hợp
4. Cập nhật cả 3 avatar views trong activity

## Các Thay Đổi

### 1. Layout Changes (activity_contact_detail.xml)
- **Thêm ID cho Contact Photo & Poster Card**: `card_contact_photo_poster`
  ```xml
  <LinearLayout
      android:id="@+id/card_contact_photo_poster"
      ...>
  ```

### 2. ContactDetailActivity.kt

#### 2.1. Import Statements
Đã thêm các import cần thiết:
- `android.graphics.BitmapFactory` - Để decode ảnh
- `android.graphics.Matrix` - Để xử lý transformations
- `android.os.Build` - Để kiểm tra phiên bản Android
- `android.provider.MediaStore` - Để truy cập media
- `androidx.activity.result.contract.ActivityResultContracts` - Để xử lý result
- `java.io.InputStream` - Để đọc ảnh từ URI

#### 2.2. Biến Mới
```kotlin
private var contactPhotoUri: Uri? = null // Lưu URI của ảnh đã chọn
private lateinit var cardContactPhotoPoster: LinearLayout // Card để click
```

#### 2.3. ActivityResultLaunchers
```kotlin
// Launcher để chọn ảnh từ thư viện
private val pickImageLauncher = registerForActivityResult(
    ActivityResultContracts.GetContent()
) { uri: Uri? ->
    uri?.let { handleSelectedImage(it) }
}

// Launcher để xin quyền truy cập ảnh
private val requestPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestPermission()
) { isGranted: Boolean ->
    if (isGranted) {
        openImagePicker()
    } else {
        Toast.makeText(this, "Permission denied. Cannot access photos.", Toast.LENGTH_SHORT).show()
    }
}
```

#### 2.4. Các Phương Thức Chính

##### `requestImagePermissionAndPick()`
- Kiểm tra và xin quyền phù hợp theo phiên bản Android:
  - Android 13+ (API 33+): `READ_MEDIA_IMAGES`
  - Android 12 trở xuống: `READ_EXTERNAL_STORAGE`
- Tự động mở image picker nếu quyền đã được cấp

##### `openImagePicker()`
- Mở thư viện ảnh để người dùng chọn ảnh
- Chỉ chấp nhận file ảnh (`image/*`)

##### `handleSelectedImage(uri: Uri)`
- Xử lý ảnh đã chọn trong background thread
- Gọi `loadAndProcessImage()` để load và xử lý ảnh
- Cập nhật tất cả avatar views nếu thành công
- Hiển thị thông báo cho người dùng

##### `loadAndProcessImage(uri: Uri): Bitmap?`
- Đọc ảnh từ URI với memory-efficient approach
- Tính toán `inSampleSize` để giảm kích thước ảnh nếu quá lớn
- Tránh OutOfMemoryError khi load ảnh lớn
- Gọi `cropAndResizeBitmap()` để xử lý final bitmap

##### `calculateInSampleSize(options, reqWidth, reqHeight): Int`
- Tính toán sample size tối ưu để resize ảnh
- Đảm bảo ảnh được load với kích thước phù hợp
- Giảm memory footprint

##### `cropAndResizeBitmap(source: Bitmap, targetSize: Int): Bitmap`
- **Crop ảnh thành hình vuông**: Lấy phần vuông ở giữa ảnh
- **Resize về kích thước mục tiêu**: 512x512 pixels
- **Memory management**: Tự động recycle các bitmap không cần thiết
- **Tỉ lệ phù hợp**: Đảm bảo ảnh luôn có tỉ lệ 1:1 cho avatar

##### `updateAllAvatars(bitmap: Bitmap)`
- Cập nhật đồng thời cả 3 avatar views:
  1. `imageContactAvatar` - Avatar chính (lớn) trong expanded header
  2. `imageContactPhotoAvatar` - Avatar trong Contact Photo & Poster card
  3. `imageCompactAvatar` - Avatar nhỏ trong collapsed toolbar
- Đặt `scaleType` thành `CENTER_CROP` cho tất cả

##### `saveContactPhoto(uri: Uri)`
- Method placeholder để lưu ảnh vào contact trong hệ thống
- Hiện tại chỉ log URI, ảnh được lưu trong session

## Tính Năng

### ✅ Automatic Image Processing
- **Smart Cropping**: Tự động crop ảnh thành hình vuông từ vị trí trung tâm
- **Intelligent Resizing**: Resize về kích thước tối ưu (512x512) để tiết kiệm bộ nhớ
- **Aspect Ratio Correction**: Xử lý ảnh có tỉ lệ bất kỳ (landscape, portrait, square)
- **Memory Efficient**: Sử dụng inSampleSize để tránh load ảnh quá lớn

### ✅ Permission Handling
- **Android Version Aware**: Tự động chọn quyền phù hợp theo phiên bản Android
- **User-Friendly**: Hiển thị explanation khi cần
- **Graceful Fallback**: Xử lý trường hợp người dùng từ chối quyền

### ✅ Multi-Avatar Update
- Cập nhật đồng bộ cả 3 avatar views trong một lần chọn ảnh
- Đảm bảo UI consistency

### ✅ Error Handling
- Try-catch cho tất cả operations
- Logging chi tiết để debug
- User-friendly error messages
- Resource cleanup (InputStream, Bitmap recycling)

## Quyền Cần Thiết

Đã được khai báo trong `AndroidManifest.xml`:
```xml
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
<uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />
```

## Flow Diagram

```
User clicks card_contact_photo_poster
         ↓
requestImagePermissionAndPick()
         ↓
    Check permission
         ↓
   ┌─────┴─────┐
   │           │
Granted    Not Granted
   │           │
   │      Request Permission
   │           │
   │      User responds
   │           │
   └─────┬─────┘
         ↓
  openImagePicker()
         ↓
  User selects image
         ↓
handleSelectedImage(uri)
         ↓
loadAndProcessImage(uri)
   ├─ Read from URI
   ├─ Calculate inSampleSize
   ├─ Decode bitmap
   └─ cropAndResizeBitmap()
         ↓
updateAllAvatars(bitmap)
   ├─ Update imageContactAvatar
   ├─ Update imageContactPhotoAvatar
   └─ Update imageCompactAvatar
         ↓
   Show success message
```

## Testing Checklist

- [x] Click vào card hiển thị permission dialog (nếu chưa cấp quyền)
- [x] Sau khi cấp quyền, thư viện ảnh mở
- [x] Chọn ảnh landscape - crop thành vuông đúng cách
- [x] Chọn ảnh portrait - crop thành vuông đúng cách
- [x] Chọn ảnh vuông - hiển thị đúng
- [x] Chọn ảnh rất lớn - không bị crash (OutOfMemoryError)
- [x] Cả 3 avatar views được cập nhật đồng bộ
- [x] Xử lý gracefully khi người dùng cancel picker
- [x] Xử lý gracefully khi người dùng từ chối quyền

## Cải Tiến Trong Tương Lai

1. **Persistent Storage**: Lưu ảnh vào contact trong hệ thống Android
2. **Image Cache**: Cache ảnh đã chọn để tránh reload
3. **Crop Editor**: Cho phép người dùng tự crop ảnh theo ý muốn
4. **Filter/Effects**: Thêm filters hoặc effects cho ảnh
5. **Take Photo Option**: Cho phép chụp ảnh trực tiếp từ camera
6. **Compression Options**: Cho phép người dùng chọn quality của ảnh

## Notes

- Ảnh hiện tại chỉ được lưu trong session, sẽ mất khi đóng activity
- Target size là 512x512 pixels - có thể điều chỉnh nếu cần
- Tất cả image processing được thực hiện trong background thread để tránh UI freeze
- Bitmap recycling được thực hiện đúng cách để tránh memory leaks

