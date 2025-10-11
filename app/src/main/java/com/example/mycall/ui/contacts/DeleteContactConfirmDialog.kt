package com.example.mycall.ui.contacts

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Window
import android.widget.LinearLayout
import android.widget.TextView
import com.example.mycall.R
import com.example.mycall.data.contact.Contact
import com.example.mycall.utils.VibrationManager

/**
 * Custom dialog để xác nhận xóa contact
 */
class DeleteContactConfirmDialog(
    context: Context,
    private val contact: Contact,
    private val onDeleteConfirmed: () -> Unit
) : Dialog(context) {

    private lateinit var vibrationManager: VibrationManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        
        val view = LayoutInflater.from(context).inflate(
            R.layout.dialog_delete_contact_confirm,
            null
        )
        
        setContentView(view)
        
        vibrationManager = VibrationManager.getInstance(context)
        
        // Set window attributes
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.9).toInt(),
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        )
        
        setupViews(view)
    }
    
    private fun setupViews(view: android.view.View) {
        // Set contact name
        val textContactName = view.findViewById<TextView>(R.id.text_contact_name)
        textContactName.text = contact.displayName
        
        // Cancel button
        val btnCancel = view.findViewById<LinearLayout>(R.id.btn_cancel)
        btnCancel.setOnClickListener {
            vibrationManager.vibrateButtonClick()
            dismiss()
        }
        
        // Delete button
        val btnDelete = view.findViewById<LinearLayout>(R.id.btn_delete)
        btnDelete.setOnClickListener {
            vibrationManager.vibrateImportantButton()
            dismiss()
            onDeleteConfirmed()
        }
    }
}

