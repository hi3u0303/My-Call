package com.example.mycall.ui.blocking

import android.app.Dialog
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import com.example.mycall.call.CallScreeningHelper
import com.example.mycall.utils.SoundManager

/**
 * Dialog hiển thị thống kê chặn cuộc gọi
 */
class BlockingStatsDialog(
    private val stats: CallScreeningHelper.BlockingStats
) : DialogFragment() {
    
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val soundManager = SoundManager.getInstance(requireContext())
        val message = buildString {
            appendLine("📊 Thống kê chặn cuộc gọi")
            appendLine()
            appendLine("🔢 Số bị chặn trong ứng dụng: ${stats.appBlocked}")
            appendLine("🤖 Số bị chặn trong hệ thống: ${stats.systemBlocked}")
            appendLine("📡 Số bị chặn từ nhà mạng: ${stats.carrierBlocked}")
            appendLine()
            appendLine("⚙️ Phương pháp hiện tại: ${getMethodDisplayName(stats.currentMethod)}")
            appendLine()
            appendLine("💡 Lưu ý:")
            appendLine("• Ứng dụng: Tự reject call trong app")
            appendLine("• Hệ thống: Dùng BlockedNumberContract (Android 7+)")
            appendLine("• Nhà mạng: Chặn trực tiếp từ trạm")
        }
        
        return AlertDialog.Builder(requireContext())
            .setTitle("Thống kê chặn cuộc gọi")
            .setMessage(message)
            .setPositiveButton("Đóng") { _, _ ->
                soundManager.playKeyClickSound()
            }
            .create()
    }
    
    private fun getMethodDisplayName(method: String): String {
        return when (method) {
            CallScreeningHelper.BLOCKING_METHOD_APP -> "Ứng dụng"
            CallScreeningHelper.BLOCKING_METHOD_SYSTEM -> "Hệ thống Android"
            CallScreeningHelper.BLOCKING_METHOD_CARRIER -> "Nhà mạng"
            else -> "Không xác định"
        }
    }
}
