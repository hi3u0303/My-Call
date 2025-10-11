package com.example.mycall.ui.blocking

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Window
import com.example.mycall.data.contact.Contact
import com.example.mycall.databinding.DialogConfirmBlockContactBinding
import com.example.mycall.utils.AvatarHelper
import com.example.mycall.utils.SoundManager

/**
 * Dialog xác nhận block contact với iOS-like design
 * Hiển thị avatar, tên và số điện thoại của contact
 */
class ConfirmBlockContactDialog(
    context: Context,
    private val contact: Contact,
    private val onConfirmBlock: (Contact) -> Unit,
    private val onCancelClick: (() -> Unit)? = null
) : Dialog(context) {
    
    private lateinit var binding: DialogConfirmBlockContactBinding
    private lateinit var soundManager: SoundManager
    private lateinit var avatarHelper: AvatarHelper
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Remove default dialog styling
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        
        // Inflate custom layout
        binding = DialogConfirmBlockContactBinding.inflate(LayoutInflater.from(context))
        setContentView(binding.root)
        
        // Initialize helpers
        soundManager = SoundManager.getInstance(context)
        avatarHelper = AvatarHelper(context)
        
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
        // Set contact avatar
        avatarHelper.setupAvatar(binding.imageContactAvatar, contact)
        
        // Set contact name
        binding.textContactName.text = contact.displayName
        
        // Set phone number
        binding.textPhoneNumber.text = contact.phoneNumber
        
        // Cancel button
        binding.btnCancel.setOnClickListener {
            soundManager.playKeyClickSound()
            onCancelClick?.invoke()
            dismiss()
        }
        
        // Block button
        binding.btnBlock.setOnClickListener {
            soundManager.playKeyClickSound()
            onConfirmBlock(contact)
            dismiss()
        }
    }
}

