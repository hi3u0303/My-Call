package com.example.mycall.ui.contacts

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.Toast
import android.graphics.RenderEffect
import android.graphics.BlurMaskFilter
import android.widget.ImageView
import android.widget.TextView
import android.graphics.drawable.GradientDrawable
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.ColorDrawable
 
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.mycall.R
import com.example.mycall.data.contact.Contact
import com.example.mycall.data.sim.SIMAccount
import com.example.mycall.data.sim.SIMHelper
import com.example.mycall.call.CallOutgoingManager

class ContactContextMenu(
    private val context: Context,
    private val contact: Contact,
    private val onContactDeleted: () -> Unit
){
    
    private lateinit var headerPopupWindow: PopupWindow
    private lateinit var optionsPopupWindow: PopupWindow
    private lateinit var overlayPopupWindow: PopupWindow
    private lateinit var simHelper: SIMHelper
    private lateinit var callOutgoingManager: CallOutgoingManager
    private var rootView: ViewGroup? = null
    private var dimView: View? = null
    private var isDismissingAll: Boolean = false
    
    fun show(anchorView: View) {
        simHelper = SIMHelper(context)
        callOutgoingManager = CallOutgoingManager(context)
        
        // Lấy root view và áp dụng blur effect
        applyBlurEffect()

        // Không cần làm nổi item được long-press: clear pressed/highlight state
        anchorView.post {
            anchorView.isPressed = false
            anchorView.refreshDrawableState()
        }
        
        val inflater = LayoutInflater.from(context)
        // Inflate header (context_menu_contact) and options (context_menu_contact_options)
        val headerView = inflater.inflate(R.layout.context_menu_contact, null)
        val optionsView = inflater.inflate(R.layout.context_menu_contact_options, null)

        // Setup content
        setupContactInfo(headerView)
        setupMenuItems(optionsView)

        headerPopupWindow = PopupWindow(
            headerView,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            true
        )
        optionsPopupWindow = PopupWindow(
            optionsView,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            true
        )

        headerPopupWindow.setBackgroundDrawable(
            ContextCompat.getDrawable(context, R.drawable.context_menu_background)
        )
        optionsPopupWindow.setBackgroundDrawable(
            ContextCompat.getDrawable(context, R.drawable.context_menu_background)
        )

        headerPopupWindow.isOutsideTouchable = false
        optionsPopupWindow.isOutsideTouchable = false
        headerPopupWindow.isFocusable = true
        optionsPopupWindow.isFocusable = true

        // Đặt chiều rộng header là match_parent theo màn hình (trừ margin)
        run {
            val dm = context.resources.displayMetrics
            val density = dm.density
            val horizontalMargin = (16 * density * 2).toInt() // ~16dp mỗi bên
            val desiredHeaderWidth = (dm.widthPixels - horizontalMargin).coerceAtLeast(0)
            headerView.layoutParams = ViewGroup.LayoutParams(desiredHeaderWidth, ViewGroup.LayoutParams.WRAP_CONTENT)
            headerPopupWindow.width = desiredHeaderWidth
        }

        // Đồng bộ đóng mở
        val syncDismiss = {
            if (!isDismissingAll) dismissAll()
        }
        headerPopupWindow.setOnDismissListener { syncDismiss() }
        optionsPopupWindow.setOnDismissListener { syncDismiss() }

        // Overlay bắt outside tap/back để đóng cả hai (hiển thị trước để nhận focus)
        showOverlay(anchorView)
        // Hiển thị hai popup cạnh nhau, options dưới header
        showDualPopupsWithPositionAdjustment(anchorView)
    }
    
    private fun showDualPopupsWithPositionAdjustment(anchorView: View) {
        // Lấy kích thước màn hình và anchor view
        val displayMetrics = context.resources.displayMetrics
        val screenHeight = displayMetrics.heightPixels
        val screenWidth = displayMetrics.widthPixels
        
        // Lấy vị trí của anchor view
        val location = IntArray(2)
        anchorView.getLocationOnScreen(location)
        val anchorX = location[0]
        val anchorY = location[1]
        val anchorHeight = anchorView.height
        val anchorWidth = anchorView.width
        
        // Measure từng popup view
        val headerView = headerPopupWindow.contentView
        headerView.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        val optionsView = optionsPopupWindow.contentView
        optionsView.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        val headerHeight = headerView.measuredHeight
        val headerWidth = headerView.measuredWidth
        val optionsHeight = optionsView.measuredHeight
        val optionsWidth = optionsView.measuredWidth
        val spacing = (8 * context.resources.displayMetrics.density).toInt()
        val combinedHeight = headerHeight + spacing + optionsHeight
        val combinedWidth = maxOf(headerWidth, optionsWidth)
        
        // Tính toán vị trí hiển thị
        var popupX = 0
        var popupY = -anchorHeight // mặc định hiển thị bên dưới item
        
        // Kiểm tra nếu hiển thị dưới sẽ bị che
        val spaceBelow = screenHeight - anchorY - anchorHeight
        val spaceAbove = anchorY
        
        if (spaceBelow < combinedHeight && spaceAbove > combinedHeight) {
            // Hiển thị phía trên item
            popupY = -combinedHeight - anchorHeight
        } else if (spaceBelow < combinedHeight && spaceAbove < combinedHeight) {
            // Cả trên và dưới đều không đủ chỗ, hiển thị ở giữa màn hình
            popupY = (screenHeight - combinedHeight) / 2 - anchorY
        }
        
        // Kiểm tra vị trí ngang
        if (anchorX + combinedWidth > screenWidth) {
            // Popup sẽ bị tràn ra ngoài màn hình bên phải
            popupX = screenWidth - combinedWidth - anchorX - 20 // margin 20px
        }
        
        // Đảm bảo popup không bị tràn ra ngoài màn hình bên trái
        if (anchorX + popupX < 0) {
            popupX = -anchorX + 20 // Thêm margin 20px
        }
        
        // Show header trước, options phía dưới
        // Dịch options sang phải 16dp
        val optionsOffsetX = popupX + (16 * context.resources.displayMetrics.density).toInt()
        headerPopupWindow.showAsDropDown(anchorView, popupX, popupY)
        optionsPopupWindow.showAsDropDown(anchorView, optionsOffsetX, popupY + headerHeight + spacing)
    }
    
    private fun setupContactInfo(menuView: View) {
        val contactName = menuView.findViewById<TextView>(R.id.contact_name)
        val contactPhone = menuView.findViewById<TextView>(R.id.contact_phone)
        val contactAvatar = menuView.findViewById<ImageView>(R.id.contact_avatar)
        
        // Hiển thị tên và số điện thoại contact
        contactName.text = contact.displayName
        contactPhone.text = contact.phoneNumber
        
        // Tạo avatar với initials
        createAvatarWithInitials(contactAvatar, contact.displayName)
    }
    
    private fun createAvatarWithInitials(imageView: ImageView, displayName: String) {
        // Lấy initials từ tên
        val initials = getInitials(displayName)
        
        // Tạo custom drawable với initials
        val drawable = object : Drawable() {
            private val paint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#757575")
                style = Paint.Style.FILL
            }
            
            private val textPaint = Paint().apply {
                isAntiAlias = true
                color = Color.WHITE
                textSize = 16f * context.resources.displayMetrics.density
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            
            override fun draw(canvas: Canvas) {
                val bounds = bounds
                val centerX = bounds.centerX().toFloat()
                val centerY = bounds.centerY().toFloat()
                val radius = bounds.width().coerceAtMost(bounds.height()) / 2f
                
                // Vẽ hình tròn
                canvas.drawCircle(centerX, centerY, radius, paint)
                
                // Vẽ text
                val textY = centerY + (textPaint.descent() - textPaint.ascent()) / 2 - textPaint.descent()
                canvas.drawText(initials, centerX, textY, textPaint)
            }
            
            override fun setAlpha(alpha: Int) {}
            override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}
            override fun getOpacity(): Int = android.graphics.PixelFormat.OPAQUE
        }
        
        imageView.setImageDrawable(drawable)
    }
    
    private fun getInitials(displayName: String): String {
        val words = displayName.trim().split("\\s+".toRegex())
        return when {
            words.isEmpty() -> "?"
            words.size == 1 -> words[0].take(1).uppercase()
            else -> "${words[0].take(1)}${words.last().take(1)}".uppercase()
        }
    }
    
    private fun setupMenuItems(menuView: View) {
        // Message option
        menuView.findViewById<LinearLayout>(R.id.option_message).setOnClickListener {
            openMessageApp()
            dismissAll()
        }
        
        // Call option
        menuView.findViewById<LinearLayout>(R.id.option_call).setOnClickListener {
            makeCall()
            dismissAll()
        }
        
        // Copy option
        menuView.findViewById<LinearLayout>(R.id.option_copied).setOnClickListener {
            copyPhoneNumber()
            dismissAll()
        }
        
        // Share option
        menuView.findViewById<LinearLayout>(R.id.option_share).setOnClickListener {
            shareContact()
            dismissAll()
        }
        
        // Delete option
        menuView.findViewById<LinearLayout>(R.id.option_delete).setOnClickListener {
            deleteContact()
            dismissAll()
        }
    }

    private fun dismissAll() {
        if (isDismissingAll) return
        isDismissingAll = true
        try {
            if (this::headerPopupWindow.isInitialized && headerPopupWindow.isShowing) headerPopupWindow.dismiss()
            if (this::optionsPopupWindow.isInitialized && optionsPopupWindow.isShowing) optionsPopupWindow.dismiss()
            if (this::overlayPopupWindow.isInitialized && overlayPopupWindow.isShowing) overlayPopupWindow.dismiss()
        } finally {
            removeBlurEffect()
            isDismissingAll = false
        }
    }

    private fun showOverlay(anchorView: View) {
        val overlayView = View(context).apply {
            setBackgroundColor(Color.TRANSPARENT)
            isClickable = true
            isFocusable = true
            isFocusableInTouchMode = true
            setOnClickListener { dismissAll() }
            setOnKeyListener { _, keyCode, event ->
                if (keyCode == android.view.KeyEvent.KEYCODE_BACK && event.action == android.view.KeyEvent.ACTION_UP) {
                    dismissAll()
                    true
                } else false
            }
        }
        overlayPopupWindow = PopupWindow(
            overlayView,
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
            true
        ).apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            isOutsideTouchable = false
            isFocusable = true
        }
        // Hiển thị overlay phủ toàn màn hình để nhận tap ra ngoài
        if (context is androidx.fragment.app.FragmentActivity) {
            val activity = context as androidx.fragment.app.FragmentActivity
            overlayPopupWindow.showAtLocation(activity.window.decorView, android.view.Gravity.NO_GRAVITY, 0, 0)
        } else {
            overlayPopupWindow.showAtLocation(anchorView, android.view.Gravity.NO_GRAVITY, 0, 0)
        }
        // Bảo đảm overlay nhận focus ngay, để Back lần đầu được capture
        overlayView.requestFocus()
    }
    
    private fun applyBlurEffect() {
        if (context is androidx.fragment.app.FragmentActivity) {
            val activity = context as androidx.fragment.app.FragmentActivity
            rootView = activity.findViewById<ViewGroup>(android.R.id.content)
            
            // Kiểm tra API level để sử dụng RenderEffect
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                rootView?.setRenderEffect(
                    RenderEffect.createBlurEffect(
                    44f, // radius X (increase for slightly stronger blur)
                    44f, // radius Y (increase for slightly stronger blur)
                        android.graphics.Shader.TileMode.CLAMP
                    )
                )
            }

            // Thêm lớp phủ làm mờ với màu #D6D6D6
            if (dimView == null) {
                dimView = View(context).apply {
                    setBackgroundColor(Color.parseColor("#D0CFCF"))
                    alpha = 0.5f
                    isClickable = false
                }
                rootView?.addView(
                    dimView,
                    ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                )
            }
        }
    }
    
    private fun removeBlurEffect() {
        // Kiểm tra API level để sử dụng RenderEffect
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            rootView?.setRenderEffect(null)
        }
        // Gỡ lớp phủ làm mờ
        dimView?.let { view ->
            (view.parent as? ViewGroup)?.removeView(view)
        }
        dimView = null
        rootView = null
    }
    
    private fun openMessageApp() {
        val intent = Intent(Intent.ACTION_SENDTO)
        intent.data = Uri.parse("sms:${contact.phoneNumber}")
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        context.startActivity(intent)
    }
    
    private fun makeCall() {
        if (checkCallPermission()) {
            // Kiểm tra có thể thực hiện cuộc gọi không
            if (!callOutgoingManager.canMakeCall(contact.phoneNumber)) {
                val error = callOutgoingManager.getCallError(contact.phoneNumber)
                Toast.makeText(context, error ?: "Không thể thực hiện cuộc gọi", Toast.LENGTH_LONG).show()
                return
            }
            
            // Luôn hiển thị dialog chọn SIM
            val availableSIMs = simHelper.getAvailableSIMCards()
            val dialog = SIMSelectionDialog(availableSIMs) { selectedSIM ->
                performCall(selectedSIM)
            }
            
            // Cần context là Activity để show dialog
            if (context is androidx.fragment.app.FragmentActivity) {
                dialog.show((context as androidx.fragment.app.FragmentActivity).supportFragmentManager, "sim_selection_context_menu")
            }
        } else {
            requestCallPermission()
        }
    }
    
    private fun performCall(simAccount: SIMAccount) {
        try {
            android.util.Log.d("ContactContextMenu", "Making call to: ${contact.phoneNumber} with SIM: ${simAccount.displayName}")
            
            val success = callOutgoingManager.makeOutgoingCall(
                phoneNumber = contact.phoneNumber,
                callerDisplayName = contact.displayName,
                simAccount = simAccount
            )
            
            if (success) {
                android.util.Log.d("ContactContextMenu", "Call initiated successfully")
                // Lưu SIM đã sử dụng cho số này
                simHelper.saveCustomSIM(contact.phoneNumber, simAccount)
                // Refresh RecentsFragment nếu có để cập nhật danh sách cuộc gọi
                refreshRecentsFragmentIfNeeded()
            } else {
                Toast.makeText(context, "Không thể thực hiện cuộc gọi", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            android.util.Log.e("ContactContextMenu", "Error making call", e)
            Toast.makeText(context, "Lỗi khi thực hiện cuộc gọi: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    /**
     * Refresh RecentsFragment nếu nó đang được hiển thị
     */
    private fun refreshRecentsFragmentIfNeeded() {
        try {
            if (context is com.example.mycall.MainActivity) {
                // Sử dụng phương thức từ MainActivity để refresh RecentsFragment
                (context as com.example.mycall.MainActivity).refreshRecentsFragmentIfNeeded()
            }
        } catch (e: Exception) {
            // Ignore errors - không quan trọng nếu không thể refresh
            android.util.Log.d("ContactContextMenu", "Could not refresh RecentsFragment", e)
        }
    }
    
    private fun copyPhoneNumber() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Phone Number", contact.phoneNumber)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "Copy successful!", Toast.LENGTH_SHORT).show()
    }
    
    private fun shareContact() {
        val shareIntent = Intent(Intent.ACTION_SEND)
        shareIntent.type = "text/plain"
        val shareText = "Liên hệ: ${contact.displayName}\nSố điện thoại: ${contact.phoneNumber}"
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText)
        shareIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        context.startActivity(Intent.createChooser(shareIntent, "Chia sẻ liên hệ"))
    }
    
    private fun deleteContact() {
        // TODO: Implement actual contact deletion from system contacts
        // For now, just show a confirmation and call the callback
        Toast.makeText(context, "Đã xóa liên hệ: ${contact.displayName}", Toast.LENGTH_SHORT).show()
        onContactDeleted()
    }
    
    private fun checkCallPermission(): Boolean {
        return ActivityCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    private fun requestCallPermission() {
        if (context is androidx.fragment.app.FragmentActivity) {
            androidx.core.app.ActivityCompat.requestPermissions(
                context as androidx.fragment.app.FragmentActivity,
                arrayOf(Manifest.permission.CALL_PHONE),
                REQUEST_CALL_PERMISSION
            )
        }
    }
    
    companion object {
        private const val REQUEST_CALL_PERMISSION = 1001
    }
}
