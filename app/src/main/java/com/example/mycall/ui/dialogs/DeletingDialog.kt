package com.example.mycall.ui.dialogs

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.animation.AnimationUtils
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.DialogFragment
import com.example.mycall.R

/**
 * Dialog hiển thị trạng thái "deleting" với animation đẹp mắt
 */
class DeletingDialog : DialogFragment() {
    
    private var message: String = "Deleting..."
    private var onDeleteCompleted: (() -> Unit)? = null
    
    companion object {
        private const val ARG_MESSAGE = "message"
        
        fun newInstance(message: String = "Deleting..."): DeletingDialog {
            val dialog = DeletingDialog()
            val args = Bundle()
            args.putString(ARG_MESSAGE, message)
            dialog.arguments = args
            return dialog
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            message = it.getString(ARG_MESSAGE, "Đang xóa...")
        }
    }
    
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.setCancelable(false)
        dialog.setCanceledOnTouchOutside(false)
        return dialog
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.dialog_deleting, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        val textMessage = view.findViewById<TextView>(R.id.text_message)
        val imageLoading = view.findViewById<ImageView>(R.id.image_loading)
        
        // Set message
        textMessage.text = message
        
        // Start loading animation
        startLoadingAnimation(imageLoading)
    }
    
    private fun startLoadingAnimation(imageView: ImageView) {
        // Sử dụng animation xoay mượt mà hơn
        val rotateAnimation = AnimationUtils.loadAnimation(requireContext(), R.anim.rotate_smooth)
        imageView.startAnimation(rotateAnimation)
    }
    
    /**
     * Thiết lập callback khi xóa hoàn thành
     */
    fun setOnDeleteCompleted(callback: () -> Unit) {
        onDeleteCompleted = callback
    }
    
    /**
     * Hiển thị thông báo xóa hoàn thành và đóng dialog
     */
    fun showDeleteCompleted() {
        onDeleteCompleted?.invoke()
        dismiss()
    }
    
    /**
     * Hiển thị lỗi xóa và đóng dialog
     */
    fun showDeleteError(errorMessage: String) {
        // Có thể hiển thị thông báo lỗi nếu cần
        dismiss()
    }
}
