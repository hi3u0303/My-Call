package com.example.mycall.ui.blocking

import android.app.Dialog
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import com.example.mycall.call.CallScreeningHelper
import com.example.mycall.utils.SoundManager

/**
 * Dialog hiển thị chi tiết thông tin số điện thoại
 */
class NumberDetailsDialog : DialogFragment() {
    
    companion object {
        private const val ARG_NUMBER_INFO = "number_info"
        
        fun newInstance(numberInfo: CallScreeningHelper.NumberInfo): NumberDetailsDialog {
            val dialog = NumberDetailsDialog()
            val args = Bundle().apply {
                putString(ARG_NUMBER_INFO, numberInfo.originalNumber)
            }
            dialog.arguments = args
            return dialog
        }
    }
    
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val phoneNumber = arguments?.getString(ARG_NUMBER_INFO) ?: ""
        val callScreeningHelper = CallScreeningHelper(requireContext())
        val numberInfo = callScreeningHelper.getNumberInfo(phoneNumber)
        val soundManager = SoundManager.getInstance(requireContext())
        
        val message = buildString {
            appendLine("📞 Thông tin số điện thoại")
            appendLine()
            appendLine("🔢 Số gốc: ${numberInfo.originalNumber}")
            appendLine("🔧 Số chuẩn hóa: ${numberInfo.normalizedNumber}")
            appendLine()
            appendLine("🚫 Trạng thái chặn:")
            appendLine("• Bị chặn: ${if (numberInfo.isBlocked) "Có" else "Không"}")
            appendLine("• Spam: ${if (numberInfo.isSpam) "Có" else "Không"}")
            appendLine()
            appendLine("ℹ️ Thông tin khác:")
            appendLine("• Khẩn cấp: ${if (numberInfo.isEmergency) "Có" else "Không"}")
            appendLine("• Quốc tế: ${if (numberInfo.isInternational) "Có" else "Không"}")
        }
        
        return AlertDialog.Builder(requireContext())
            .setTitle("Chi tiết số điện thoại")
            .setMessage(message)
            .setPositiveButton("Đóng") { _, _ ->
                soundManager.playKeyClickSound()
            }
            .create()
    }
}
