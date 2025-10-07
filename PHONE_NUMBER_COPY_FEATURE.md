# Phone Number Copy Feature Implementation

## Tổng quan
Đã thêm chức năng ấn giữ (long press) vào các item trong `recycler_view_phone_numbers` để hiển thị popup menu copy và cho phép người dùng copy số điện thoại vào clipboard với hiệu ứng làm mờ background.

## Các thay đổi đã thực hiện

### 1. Cập nhật SimplePhoneNumberAdapter
- **File**: `app/src/main/java/com/example/mycall/ui/adapter/SimplePhoneNumberAdapter.kt`
- **Thay đổi**: 
  - Thêm parameter `onLongPress: (View, String) -> Unit` vào constructor
  - Thêm `setOnLongClickListener` trong `onBindViewHolder`
  - Truyền view vào callback để làm anchor cho popup menu
  - Return `true` để consume long press event

### 2. Tạo Popup Menu
- **File**: `app/src/main/res/menu/phone_number_popup_menu.xml`
- **Mô tả**: Menu popup với item "Copy Phone Number" và icon copy

### 3. Cập nhật Utility Class
- **File**: `app/src/main/java/com/example/mycall/utils/PhoneNumberCopyDialog.kt`
- **Chức năng**:
  - Hiển thị popup menu thay vì dialog
  - Thêm hiệu ứng làm mờ background với overlay
  - Animation fade in/out cho overlay
  - Xử lý copy vào clipboard
  - Hiển thị Toast thông báo copy thành công
  - Tự động xóa overlay khi popup dismiss

### 4. Tạo Drawable Resources
- **File**: `app/src/main/res/drawable/ic_copy.xml`
- **Mô tả**: Icon copy cho popup menu

### 5. Cập nhật ContactDetailActivity
- **File**: `app/src/main/java/com/example/mycall/ui/contact/ContactDetailActivity.kt`
- **Thay đổi**:
  - Import `PhoneNumberCopyDialog`
  - Cập nhật cả 2 nơi khởi tạo `SimplePhoneNumberAdapter` để thêm `onLongPress` callback
  - Truyền view và phoneNumber vào `PhoneNumberCopyDialog.show()`

### 6. Cập nhật Layout Item
- **File**: `app/src/main/res/layout/item_phone_number.xml`
- **Thay đổi**:
  - Thêm `android:background="?android:attr/selectableItemBackground"`
  - Thêm `android:clickable="true"` và `android:focusable="true"`

## Cách sử dụng
1. Mở ContactDetailActivity
2. Cuộn xuống phần Phone Numbers
3. Ấn giữ (long press) vào bất kỳ số điện thoại nào
4. Popup menu sẽ hiển thị ngay tại vị trí long press
5. Background activity sẽ bị làm mờ với hiệu ứng fade
6. Nhấn "Copy Phone Number" để copy vào clipboard
7. Popup menu tự động đóng và background trở lại bình thường

## Tính năng
- ✅ Long press để hiển thị popup menu copy
- ✅ Popup menu hiển thị ngay tại vị trí long press
- ✅ Hiệu ứng làm mờ background với overlay
- ✅ Animation fade in/out mượt mà (200ms)
- ✅ Copy số điện thoại vào clipboard
- ✅ Toast thông báo copy thành công
- ✅ Tự động xóa overlay khi popup dismiss
- ✅ Hiệu ứng ripple khi long press
- ✅ Tương thích với chức năng click để gọi điện hiện có

## Lưu ý
- Chức năng click để gọi điện vẫn hoạt động bình thường
- Long press sẽ hiển thị popup menu copy
- Popup menu hiển thị ngay tại vị trí long press
- Background activity bị làm mờ khi popup hiển thị
- Số điện thoại được copy sẽ có format giống như hiển thị
- Overlay tự động được xóa khi popup dismiss
