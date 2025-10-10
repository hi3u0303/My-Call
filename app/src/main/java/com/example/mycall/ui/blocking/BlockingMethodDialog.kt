package com.example.mycall.ui.blocking

import android.app.Dialog
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import com.example.mycall.call.CallScreeningHelper
import com.example.mycall.utils.SoundManager

/**
 * Dialog chọn phương pháp chặn cuộc gọi
 */
class BlockingMethodDialog(
    private val onMethodSelected: (String) -> Unit
) : DialogFragment() {
    
    private val methods = listOf(
        CallScreeningHelper.BLOCKING_METHOD_APP to "Ứng dụng (Tự reject call)",
        CallScreeningHelper.BLOCKING_METHOD_SYSTEM to "Hệ thống Android (BlockedNumberContract)",
        CallScreeningHelper.BLOCKING_METHOD_CARRIER to "Nhà mạng (Chặn từ trạm)"
    )
    
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val methodNames = methods.map { it.second }.toTypedArray()
        val soundManager = SoundManager.getInstance(requireContext())
        
        return AlertDialog.Builder(requireContext())
            .setTitle("Chọn phương pháp chặn")
            .setItems(methodNames) { _, which ->
                soundManager.playKeyClickSound()
                val selectedMethod = methods[which].first
                onMethodSelected(selectedMethod)
            }
            .setNegativeButton("Hủy") { _, _ ->
                soundManager.playKeyClickSound()
            }
            .create()
    }
}
