package com.example.mycall.call

/**
 * Enum để định nghĩa các trạng thái cuộc gọi
 */
enum class CallState {
    IDLE,           // Trạng thái rảnh
    UNKNOWN,        // Trạng thái không xác định
    NEW,           // Cuộc gọi mới
    RINGING,       // Cuộc gọi đến đang đổ chuông
    CONNECTING,    // Đang kết nối
    DIALING,       // Cuộc gọi đi đang đổ chuông (chờ người nhận nhấc máy)
    ACTIVE,        // Cuộc gọi đang diễn ra
    HOLDING,       // Cuộc gọi tạm dừng
    DISCONNECTED   // Cuộc gọi đã kết thúc
}
