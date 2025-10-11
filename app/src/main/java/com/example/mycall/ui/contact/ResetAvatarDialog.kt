package com.example.mycall.ui.contact

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Window
import com.example.mycall.databinding.DialogResetAvatarBinding
import com.example.mycall.utils.SoundManager

/**
 * Dialog xác nhận reset avatar về chữ cái đầu
 * Hiển thị tên contact và xác nhận hành động
 */
class ResetAvatarDialog(
    context: Context,
    private val contactName: String,
    private val onConfirmReset: () -> Unit,
    private val onCancelClick: (() -> Unit)? = null
) : Dialog(context) {
    
    private lateinit var binding: DialogResetAvatarBinding
    private lateinit var soundManager: SoundManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Remove default dialog styling
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        
        // Inflate custom layout
        binding = DialogResetAvatarBinding.inflate(LayoutInflater.from(context))
        setContentView(binding.root)
        
        // Initialize helpers
        soundManager = SoundManager.getInstance(context)
        
        // Set dialog properties
        setCancelable(true)
        setCanceledOnTouchOutside(true)
        
        // Handle dialog cancellation (back button or touch outside)
        setOnCancelListener {
            onCancelClick?.invoke()
        }
        
        setupViews()
        
        // Set dialog window properties for iOS-like appearance
        window?.let { window ->
            val layoutParams = window.attributes
            layoutParams.width = (context.resources.displayMetrics.widthPixels * 0.85).toInt()
            window.attributes = layoutParams
        }
    }
    
    private fun setupViews() {
        // Cancel button
        binding.btnCancel.setOnClickListener {
            soundManager.playKeyClickSound()
            onCancelClick?.invoke()
            dismiss()
        }
        
        // Reset button
        binding.btnReset.setOnClickListener {
            soundManager.playKeyClickSound()
            onConfirmReset()
            dismiss()
        }
    }
}

