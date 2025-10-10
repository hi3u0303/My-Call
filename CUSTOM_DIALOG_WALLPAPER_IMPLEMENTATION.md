# Custom Dialog Implementation for Wallpaper Selection

## Tổng Quan
Đã thay thế AlertDialog mặc định bằng custom XML dialog cho tính năng chọn wallpaper trong `WallpaperSelectionActivity`.

## Files Đã Tạo

### 1. Layout Files

#### `dialog_reset_default_background.xml`
- Dialog xác nhận reset về background mặc định
- Bao gồm:
  - Icon wallpaper ở đầu
  - Title: "Reset to Default Background"
  - Message mô tả hành động
  - 2 nút: Cancel và Reset

#### `dialog_wallpaper_confirmation.xml`
- Dialog xác nhận khi chọn wallpaper
- Bao gồm:
  - Icon wallpaper ở đầu
  - Title: "Set Default Background"
  - Message động với tên wallpaper
  - Nút Preview (full width)
  - 2 nút: Cancel và Set

### 2. Drawable Resources

#### `bg_dialog_rounded.xml`
- Background bo góc 16dp cho dialog
- Màu trắng

#### `ic_wallpaper.xml`
- Vector icon wallpaper Material Design
- Sử dụng cho cả 2 dialog

#### `bg_button_outlined.xml`
- Background cho nút outlined (Cancel, Preview)
- Có viền 2dp, transparent background
- Ripple effect

#### `bg_button_primary.xml`
- Background cho nút primary (Reset, Set)
- Màu colorPrimary
- Ripple effect

### 3. Color Resources
Đã thêm vào `colors.xml`:
```xml
<color name="colorPrimary">#2196F3</color>
<color name="ripple_color">#1E88E5</color>
<color name="stroke_color">#E0E0E0</color>
```

## Thay Đổi Code

### WallpaperSelectionActivity.kt

#### Imports mới:
```kotlin
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.Window
import com.example.mycall.databinding.DialogResetDefaultBackgroundBinding
import com.example.mycall.databinding.DialogWallpaperConfirmationBinding
```

#### showDefaultBackgroundConfirmationDialog()
**Trước:**
- Sử dụng AlertDialog.Builder
- UI mặc định của Android

**Sau:**
- Sử dụng custom Dialog với XML layout
- Inflate `DialogResetDefaultBackgroundBinding`
- Set transparent background và width 85% màn hình
- Handle click events cho 2 nút
- Play sound khi click
- Clear selection khi dismiss

#### showWallpaperConfirmationDialog(wallpaper: WallpaperItem)
**Trước:**
- AlertDialog với 3 nút: Yes, No, Preview
- UI mặc định

**Sau:**
- Custom Dialog với layout riêng
- Inflate `DialogWallpaperConfirmationBinding`
- Set dynamic message với tên wallpaper
- 3 nút riêng biệt: Preview (full width), Cancel, Set
- Tốt hơn về UX với Preview button nổi bật
- Maintain cùng functionality

## Tính Năng

### Dialog Reset Default Background
1. **UI đẹp hơn**: Bo góc, spacing hợp lý, icon rõ ràng
2. **Button style nhất quán**: Outlined cho Cancel, Primary cho Reset
3. **Responsive**: Width 85% màn hình
4. **Animations**: Ripple effects trên buttons

### Dialog Wallpaper Confirmation
1. **3-tier button layout**: Preview nổi bật ở trên, Cancel và Set ở dưới
2. **Dynamic content**: Message thay đổi theo wallpaper được chọn
3. **Consistent design**: Cùng style với dialog reset
4. **Better UX**: Preview button dễ thấy hơn

## Cách Sử Dụng

### Trigger Reset Dialog
- Click nút "Reset" trên toolbar của WallpaperSelectionActivity
- Dialog hiện lên với 2 options:
  - **Cancel**: Đóng dialog, không làm gì
  - **Reset**: Reset về background mặc định (bg_call)

### Trigger Wallpaper Confirmation Dialog
- Click vào bất kỳ wallpaper nào trong grid
- Dialog hiện lên với 3 options:
  - **Preview**: Xem trước wallpaper trong CallActivity
  - **Cancel**: Đóng dialog
  - **Set**: Đặt làm background mặc định

## Testing

### Build Status
✅ Build thành công không có lỗi

### Testing Checklist
- [ ] Click nút Reset hiển thị dialog đúng
- [ ] Click Cancel đóng dialog
- [ ] Click Reset lưu default background
- [ ] Click wallpaper hiển thị confirmation dialog
- [ ] Click Preview mở CallActivity preview
- [ ] Click Set lưu wallpaper được chọn
- [ ] Sound effects hoạt động
- [ ] Selection clear sau khi đóng dialog

## Technical Notes

### Dialog Creation Pattern
```kotlin
val dialog = Dialog(this)
dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

val dialogBinding = DialogXxxBinding.inflate(layoutInflater)
dialog.setContentView(dialogBinding.root)

dialog.window?.apply {
    setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
    setLayout(
        (resources.displayMetrics.widthPixels * 0.85).toInt(),
        android.view.ViewGroup.LayoutParams.WRAP_CONTENT
    )
}
```

### Benefits over AlertDialog
1. **Tùy chỉnh hoàn toàn**: Có thể custom mọi aspect của UI
2. **View Binding**: Type-safe, dễ maintain
3. **Reusable**: XML có thể tái sử dụng
4. **Consistent Design**: Đồng nhất với design system của app
5. **Better animations**: Có thể add custom animations

## Future Improvements
1. Add fade in/out animations cho dialog
2. Add haptic feedback
3. Có thể show thumbnail của wallpaper trong dialog
4. Dark mode support
5. Localization cho các text strings

