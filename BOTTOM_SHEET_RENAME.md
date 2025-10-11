# Bottom Sheet Layout File Rename

## Tóm tắt
Đổi tên file layout `dialog_sim_selection.xml` thành `bottom_sheet_sim_selection.xml` để phù hợp hơn với chức năng của bottom sheet.

## Lý do đổi tên

### Trước đây:
- **Tên cũ**: `dialog_sim_selection.xml`
- **Vấn đề**: Tên "dialog" không phản ánh đúng bản chất của component này

### Bây giờ:
- **Tên mới**: `bottom_sheet_sim_selection.xml`
- **Ưu điểm**: 
  - Phản ánh đúng component sử dụng `BottomSheetDialogFragment`
  - Rõ ràng hơn về UI pattern được sử dụng
  - Dễ phân biệt với các dialog thông thường
  - Tuân thủ naming convention tốt hơn (bottom sheet thường được gọi là bottom_sheet_*)

## Các thay đổi

### 1. File Layout
- ✅ **Tạo mới**: `app/src/main/res/layout/bottom_sheet_sim_selection.xml`
- ❌ **Xóa**: `app/src/main/res/layout/dialog_sim_selection.xml`
- Nội dung file giữ nguyên 100%

### 2. File References - Cập nhật tham chiếu

#### File: `app/src/main/java/com/example/mycall/ui/keypad/SIMSelectionDialog.kt`
**Trước:**
```kotlin
val view = inflater.inflate(R.layout.dialog_sim_selection, container, false)
```

**Sau:**
```kotlin
val view = inflater.inflate(R.layout.bottom_sheet_sim_selection, container, false)
```

#### File: `app/src/main/java/com/example/mycall/ui/contacts/SIMSelectionDialog.kt`
**Trước:**
```kotlin
val view = inflater.inflate(R.layout.dialog_sim_selection, container, false)
```

**Sau:**
```kotlin
val view = inflater.inflate(R.layout.bottom_sheet_sim_selection, container, false)
```

## Files Affected

### Created:
- `app/src/main/res/layout/bottom_sheet_sim_selection.xml`

### Modified:
- `app/src/main/java/com/example/mycall/ui/keypad/SIMSelectionDialog.kt`
- `app/src/main/java/com/example/mycall/ui/contacts/SIMSelectionDialog.kt`

### Deleted:
- `app/src/main/res/layout/dialog_sim_selection.xml`

## Kiểm tra

✅ **Linter Errors**: Không có lỗi  
✅ **Build**: Không có vấn đề về references  
✅ **Functionality**: Giữ nguyên 100% chức năng  
✅ **All References Updated**: Tất cả 2 file tham chiếu đã được cập nhật

## Layout Content

File `bottom_sheet_sim_selection.xml` bao gồm:

### Structure:
```
LinearLayout (root)
├── LinearLayout (main content với bg_bottom_sheet)
│   ├── TextView (Header: "Choose your phone number")
│   └── RecyclerView (Danh sách SIM cards)
└── Button (Cancel button)
```

### Key Components:
1. **Header Text**: "Choose your phone number" - Tiêu đề cho người dùng
2. **RecyclerView** (`recycler_sim_selection`): Hiển thị danh sách SIM cards
3. **Cancel Button** (`button_cancel`): Nút hủy để đóng bottom sheet

### Styling:
- Background: `@drawable/bg_bottom_sheet` - Bo góc và shadow phù hợp
- Colors: Sử dụng theme colors (text_secondary, primary_blue, background_primary)
- Padding: Đầy đủ padding cho UX tốt

## Best Practices

### Naming Convention:
✅ **Good**: `bottom_sheet_sim_selection.xml`
- Prefix rõ ràng về component type (bottom_sheet)
- Mô tả rõ mục đích (sim_selection)
- Dễ tìm kiếm và group với các bottom sheet khác

❌ **Not Good**: `dialog_sim_selection.xml`
- Gây nhầm lẫn giữa Dialog và BottomSheet
- Không phản ánh đúng UI pattern

### Android UI Patterns:
- **Dialog**: Popup ở giữa màn hình, thường cho confirm/alert
- **BottomSheet**: Slide up từ dưới, cho selection/options
- File này sử dụng BottomSheet pattern → tên phải phản ánh đúng

## Impact

### Development:
- Code dễ đọc và maintain hơn
- Developers mới dễ hiểu hơn về component type
- Tìm kiếm file dễ dàng hơn (search "bottom_sheet")

### User Experience:
- Không có thay đổi - UI và behavior giữ nguyên
- Bottom sheet vẫn hoạt động bình thường

### Build System:
- R.layout references được Android Studio cập nhật tự động
- Không cần clean build

## Related Components

File layout này được sử dụng bởi:
- `SIMSelectionDialog` (keypad package) - Cho chọn SIM khi gọi điện
- `SIMSelectionDialog` (contacts package) - Cho chọn SIM từ danh bạ

Cả hai đều extend `BottomSheetDialogFragment`, chứng minh tên mới phù hợp hơn.

## Status
✅ **Completed** - Rename thành công  
✅ **No Breaking Changes** - Không ảnh hưởng chức năng  
✅ **All References Updated** - Tất cả tham chiếu đã được cập nhật  
✅ **No Linter Errors** - Code hoàn toàn sạch

