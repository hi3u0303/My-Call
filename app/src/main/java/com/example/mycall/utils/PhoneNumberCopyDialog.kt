package com.example.mycall.utils

import android.animation.ObjectAnimator
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import android.widget.Toast
import com.example.mycall.R

object PhoneNumberCopyDialog {
    
    fun show(context: Context, anchorView: View, phoneNumber: String) {
        val popupMenu = PopupMenu(context, anchorView)
        popupMenu.menuInflater.inflate(R.menu.phone_number_popup_menu, popupMenu.menu)
        
        // Làm mờ background activity
        val rootView = (context as? android.app.Activity)?.findViewById<ViewGroup>(android.R.id.content)
        rootView?.let { viewGroup ->
            // Tạo overlay để làm mờ
            val overlay = View(context).apply {
                setBackgroundColor(android.graphics.Color.parseColor("#40000000"))
                alpha = 0f
            }
            
            // Thêm overlay vào root view
            viewGroup.addView(overlay, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            
            // Animation fade in
            ObjectAnimator.ofFloat(overlay, "alpha", 0f, 1f).apply {
                duration = 200
                start()
            }
            
            // Xử lý click menu item
            popupMenu.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.action_copy_phone -> {
                        copyToClipboard(context, phoneNumber)
                        true
                    }
                    else -> false
                }
            }
            
            // Xử lý khi popup menu dismiss
            popupMenu.setOnDismissListener {
                // Animation fade out và xóa overlay
                ObjectAnimator.ofFloat(overlay, "alpha", 1f, 0f).apply {
                    duration = 200
                    addUpdateListener { animator ->
                        if (overlay.alpha <= 0.1f) {
                            viewGroup.removeView(overlay)
                        }
                    }
                    start()
                }
            }
        }
        
        // Hiển thị popup menu
        popupMenu.show()
    }
    
    private fun copyToClipboard(context: Context, phoneNumber: String) {
        val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clipData = ClipData.newPlainText("Phone Number", phoneNumber)
        clipboardManager.setPrimaryClip(clipData)
        
        // Hiển thị thông báo copy thành công
        Toast.makeText(context, "Phone number copied to clipboard", Toast.LENGTH_SHORT).show()
    }
}
