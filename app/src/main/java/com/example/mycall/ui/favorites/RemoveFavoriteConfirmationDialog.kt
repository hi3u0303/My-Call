package com.example.mycall.ui.favorites

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Window
import android.widget.TextView
import com.example.mycall.R

class RemoveFavoriteConfirmationDialog(
    context: Context,
    private val contactName: String,
    private val onRemoveClick: () -> Unit,
    private val onCancelClick: (() -> Unit)? = null
) : Dialog(context) {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Remove default dialog styling
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        
        // Inflate custom layout
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_remove_favorite_confirmation, null)
        setContentView(view)
        
        // Set dialog properties
        setCancelable(true)
        setCanceledOnTouchOutside(true)
        
        // Handle dialog cancellation (back button or touch outside)
        setOnCancelListener {
            onCancelClick?.invoke()
        }
        
        // Set message
        val messageTextView = view.findViewById<TextView>(R.id.text_message)
        messageTextView.text = "Do you want to remove $contactName from favorites?"
        
        // Set button listeners
        val btnCancel = view.findViewById<TextView>(R.id.btn_cancel)
        val btnRemove = view.findViewById<TextView>(R.id.btn_remove)
        
        btnCancel.setOnClickListener {
            onCancelClick?.invoke()
            dismiss()
        }
        
        btnRemove.setOnClickListener {
            onRemoveClick.invoke()
            dismiss()
        }
        
        // Set dialog window properties for iOS-like appearance
        window?.let { window ->
            val layoutParams = window.attributes
            layoutParams.width = (context.resources.displayMetrics.widthPixels * 0.75).toInt()
            window.attributes = layoutParams
        }
    }
}
