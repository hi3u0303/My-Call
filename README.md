# MyCall - Ứng dụng Gọi Điện Android

## Tính năng chính

Ứng dụng MyCall là một ứng dụng gọi điện Android với giao diện hiện đại và các tính năng đầy đủ.

### Tính năng đã triển khai:

1. **PermissionActivity** - Activity riêng biệt chạy đầu tiên khi mở ứng dụng
2. **Đặt làm ứng dụng dialer mặc định** - Cho phép ứng dụng xử lý các cuộc gọi
3. **MainActivity** - Activity chính với các tính năng gọi điện
4. **Xử lý intent từ hệ thống** - Nhận và xử lý các cuộc gọi từ ứng dụng khác
5. **Quyền hệ thống tự động** - Các quyền sẽ được hệ thống yêu cầu khi cần thiết

## Quyền cần thiết

Ứng dụng yêu cầu các quyền sau để hoạt động đầy đủ:

### Quyền cơ bản:
- `android.permission.CALL_PHONE` - Thực hiện cuộc gọi
- `android.permission.READ_PHONE_STATE` - Đọc trạng thái điện thoại  
- `android.permission.READ_CONTACTS` - Đọc danh bạ
- `android.permission.WRITE_CONTACTS` - Chỉnh sửa danh bạ
- `android.permission.READ_CALL_LOG` - Đọc lịch sử cuộc gọi
- `android.permission.WRITE_CALL_LOG` - Ghi lịch sử cuộc gọi

### Quyền cho Default Dialer:
- `android.permission.MANAGE_OWN_CALLS` - Quản lý cuộc gọi của ứng dụng
- `android.permission.READ_PHONE_NUMBERS` - Đọc số điện thoại
- `android.permission.ANSWER_PHONE_CALLS` - Trả lời cuộc gọi đến
- `android.permission.CALL_PRIVILEGED` - Thực hiện cuộc gọi đặc quyền

### Quyền bổ sung:
- `android.permission.USE_SIP` - Sử dụng SIP calls
- `android.permission.RECORD_AUDIO` - Ghi âm cuộc gọi
- `android.permission.MODIFY_AUDIO_SETTINGS` - Chỉnh sửa cài đặt âm thanh
- `android.permission.WAKE_LOCK` - Giữ màn hình sáng
- `android.permission.VIBRATE` - Rung khi có cuộc gọi

## Cấu hình Dialer Mặc định

Ứng dụng được cấu hình để có thể trở thành ứng dụng dialer mặc định với:

### Metadata:
- `android.app.role.DIALER` - Đăng ký làm dialer application
- `android.app.role.CALL_SCREENING` - Hỗ trợ call screening

### Intent Filters (Priority 1000):
- `android.intent.action.CALL` - Xử lý cuộc gọi trực tiếp
- `android.intent.action.CALL_PRIVILEGED` - Xử lý cuộc gọi đặc quyền
- `android.intent.action.DIAL` - Xử lý hành động quay số
- `android.intent.action.VIEW` - Xử lý xem số điện thoại

### Supported Schemes:
- `tel:` - Cuộc gọi điện thoại thông thường
- `voicemail:` - Voicemail
- `sip:` - SIP calls

## Cấu trúc dự án

```
app/src/main/
├── java/com/example/mycall/
│   ├── MainActivity.kt                    # Activity chính
│   └── ui/
│       ├── permission/
│       │   └── PermissionFragment.kt      # Fragment hỏi cấp quyền
│       ├── contacts/
│       ├── favorites/
│       ├── keypad/
│       ├── recents/
│       └── setting/
├── res/
│   ├── layout/
│   │   └── fragment_permission.xml        # Layout trang quyền
│   ├── drawable/                          # Icons và drawables
│   ├── navigation/
│   │   └── mobile_navigation.xml          # Navigation graph
│   └── values/
│       └── colors.xml                     # Màu sắc
└── AndroidManifest.xml                    # Manifest với quyền và intent-filter
```

## Hướng dẫn sử dụng

1. **Mở ứng dụng**: PermissionActivity sẽ chạy đầu tiên
2. **Nhấn "Đặt làm ứng dụng mặc định"**: Mở dialog để đặt làm dialer mặc định
3. **Sau khi đặt thành công**: Tự động chuyển đến MainActivity
4. **Quyền hệ thống**: Các quyền sẽ được hệ thống tự động yêu cầu khi cần thiết
5. **Bỏ qua**: Có thể nhấn "Bỏ qua bước này" để vào MainActivity mà không đặt làm default dialer
6. **Bắt buộc hoàn thành**: Người dùng PHẢI hoàn thành PermissionActivity trước khi có thể sử dụng ứng dụng

## Lưu ý kỹ thuật

- Sử dụng `ActivityResultContracts` để xử lý quyền và role requests
- `launchMode="singleTop"` để xử lý intent từ hệ thống
- Hỗ trợ Android API 21+ với xử lý đặc biệt cho Android 10+ (API 29+)
- Sử dụng Material Design với giao diện hiện đại

## Phát triển tiếp

Các tính năng có thể phát triển thêm:
- Tích hợp với hệ thống contacts
- Lịch sử cuộc gọi chi tiết
- Ghi âm cuộc gọi
- Tích hợp với các ứng dụng nhắn tin
- Dark mode
- Widget cho home screen
