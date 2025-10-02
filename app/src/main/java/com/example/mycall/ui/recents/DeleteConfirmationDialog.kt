package com.example.mycall.ui.recents

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Window
import android.widget.TextView
import com.example.mycall.R

class DeleteConfirmationDialog(
    context: Context,
    private val message: String,
    private val onDeleteClick: () -> Unit,
    private val onCancelClick: (() -> Unit)? = null
) : Dialog(context) {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Remove default dialog styling
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        
        // Inflate custom layout
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_delete_confirmation, null)
        setContentView(view)
        
        // Set dialog properties
        setCancelable(true)
        setCanceledOnTouchOutside(true)
        
        // Handle dialog cancellation (back button or touch outside)
        setOnCancelListener {
            onCancelClick?.invoke()
        }
        
        // Set message
        val messageTextView = view.findViewById<TextView>(R.id.dialog_message)
        messageTextView.text = message
        
        // Set button listeners
        val btnCancel = view.findViewById<TextView>(R.id.btn_cancel)
        val btnDelete = view.findViewById<TextView>(R.id.btn_delete)
        
        btnCancel.setOnClickListener {
            onCancelClick?.invoke()
            dismiss()
        }
        
        btnDelete.setOnClickListener {
            onDeleteClick.invoke()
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
