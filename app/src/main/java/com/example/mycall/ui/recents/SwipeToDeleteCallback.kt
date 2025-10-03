package com.example.mycall.ui.recents

import android.graphics.Canvas
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.abs
import kotlin.math.pow

class SwipeToDeleteCallback(
    private val onSwipeDelete: (position: Int, viewHolder: RecyclerView.ViewHolder) -> Unit
) : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {

    var isSwipeEnabled = true
    private var isSwipeCompleted = false
    private var currentSwipedViewHolder: RecyclerView.ViewHolder? = null

    override fun onMove(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        target: RecyclerView.ViewHolder
    ): Boolean {
        return false // We don't support move
    }

    override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
        if (isSwipeEnabled) {
            isSwipeCompleted = true
            val position = viewHolder.bindingAdapterPosition
            onSwipeDelete(position, viewHolder)
        }
    }

    override fun getMovementFlags(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder): Int {
        return if (isSwipeEnabled) {
            super.getMovementFlags(recyclerView, viewHolder)
        } else {
            0 // Disable all movements
        }
    }

    override fun onChildDraw(
        c: Canvas,
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        dX: Float,
        dY: Float,
        actionState: Int,
        isCurrentlyActive: Boolean
    ) {
        if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE) {
            currentSwipedViewHolder = viewHolder
            val itemView = viewHolder.itemView
            
            // Get the foreground and background views
            val foregroundView = itemView.findViewById<android.view.View>(com.example.mycall.R.id.foreground_layout)
            val backgroundView = itemView.findViewById<android.view.View>(com.example.mycall.R.id.background_layout)
            
            if (foregroundView != null) {
                // Only allow left swipe (dX < 0)
                if (dX < 0) {
                    // Calculate the swipe limit - consistent with RecentsFragment
                    val swipeLimit = itemView.width * 0.23f // 20% of item width (consistent with RecentsFragment)
                    val clampedDx = kotlin.math.max(dX, -swipeLimit)
                    
                    // Apply lighter easing function for smoother and slower animation
                    val progress = abs(clampedDx) / swipeLimit
                    val easedProgress = easeOutQuad(progress) // Use lighter easing
                    val finalDx = -easedProgress * swipeLimit
                    
                    // Move the foreground view with slower eased animation
                    foregroundView.translationX = finalDx
                    
                    // Show background with delayed and smooth slide-in effect
                    backgroundView?.let { bg ->
                        // Only show background after reaching threshold to avoid overlapping effects
                        if (progress > 0.15f) { // Only show when dragged 15%
                            bg.visibility = android.view.View.VISIBLE
                            
                            // Calculate separate progress for background (starting from 0.15f)
                            val backgroundProgress = ((progress - 0.15f) / 0.85f).coerceIn(0f, 1f)
                            
                            // Calculate background position with slower animation (responsive square)
                            val backgroundWidth = itemView.height.toFloat() // Width equals height (square)
                            val initialTranslationX = backgroundWidth * (1f - backgroundProgress * 0.8f) // Slower and not fully in
                            
                            // Move background from right to left slowly
                            bg.translationX = initialTranslationX
                            
                            // Fade in background slowly and smoothly
                            bg.alpha = (backgroundProgress * 0.9f).coerceIn(0f, 0.9f) // Not fully opaque
                            
                            // Scale effect for delete icon with slower animation
                            val deleteIcon = bg.findViewById<android.view.View>(com.example.mycall.R.id.btn_delete_swipe)
                            deleteIcon?.let { icon ->
                                val iconProgress = (backgroundProgress * 1.2f).coerceIn(0f, 1f)
                                val scale = 0.6f + (iconProgress * 0.4f) // Scale from 0.6 to 1.0 (lighter)
                                icon.scaleX = scale
                                icon.scaleY = scale
                                icon.alpha = iconProgress // Separate fade in for icon
                            }
                        } else {
                            // Hide background when below threshold
                            bg.visibility = android.view.View.GONE
                            bg.alpha = 0f
                        }
                    }
                    
                    // Add light visual feedback to foreground to avoid overlapping effects
                    val alpha = 1.0f - (progress * 0.15f) // Lighter fade
                    foregroundView.alpha = alpha.coerceIn(0.85f, 1.0f)
                    
                    // Light elevation effect that's slow and smooth
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                        val elevationProgress = (progress * 0.8f).coerceIn(0f, 1f) // Slower
                        foregroundView.elevation = elevationProgress * 6f // Reduced from 8dp to 6dp
                    }
                } else {
                    // Reset to original position if swiping right
                    foregroundView.translationX = 0f
                    foregroundView.alpha = 1.0f
                    foregroundView.scaleY = 1.0f
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                        foregroundView.elevation = 0f
                    }
                    backgroundView?.let { bg ->
                        bg.visibility = android.view.View.GONE
                        bg.translationX = 0f // Reset background position
                        bg.alpha = 0f
                    }
                }
            }
        } else {
            super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
        }
    }
    
    // Lighter easing function for smoother and slower animation
    private fun easeOutQuad(t: Float): Float {
        return 1f - (1f - t) * (1f - t)
    }
    
    // Original easing function (kept for compatibility)
    private fun easeOutQuart(t: Float): Float {
        return 1f - (1f - t).pow(4f)
    }

    override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
        super.clearView(recyclerView, viewHolder)
        
        // Always reset the view state to prevent bleeding to other items
        val foregroundView = viewHolder.itemView.findViewById<android.view.View>(com.example.mycall.R.id.foreground_layout)
        val backgroundView = viewHolder.itemView.findViewById<android.view.View>(com.example.mycall.R.id.background_layout)
        
        // Only animate if swipe was cancelled (not completed)
        if (!isSwipeCompleted && currentSwipedViewHolder == viewHolder) {
            foregroundView?.let { fg ->
                // Animate back to original position slowly and smoothly
                fg.animate()
                    .translationX(0f)
                    .alpha(1.0f)
                    .setDuration(800) // Much slower animation for better visibility
                    .setInterpolator(android.view.animation.DecelerateInterpolator(2.0f))
                    .withStartAction {
                        // Reset elevation immediately
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                            fg.elevation = 0f
                        }
                    }
                    .withEndAction {
                        // Ensure background is hidden after animation
                        backgroundView?.visibility = android.view.View.GONE
                        backgroundView?.alpha = 0f
                        backgroundView?.translationX = 0f // Reset background position
                        
                        // Reset delete icon scale
                        val deleteIcon = backgroundView?.findViewById<android.view.View>(com.example.mycall.R.id.btn_delete_swipe)
                        deleteIcon?.let { icon ->
                            icon.scaleX = 1f
                            icon.scaleY = 1f
                        }
                    }
                    .start()
            }
            
            // Animate background slide out slowly
            backgroundView?.let { bg ->
                val slideOutDistance = viewHolder.itemView.height.toFloat() // Slide out by square width
                bg.animate()
                    .alpha(0f)
                    .translationX(slideOutDistance) // Slide back out to right
                    .setDuration(600) // Slower animation
                    .setInterpolator(android.view.animation.AccelerateInterpolator(1.5f))
                    .withEndAction {
                        bg.visibility = android.view.View.GONE
                        bg.translationX = 0f // Reset position
                    }
                    .start()
            }
        } else {
            // If swipe was completed or this is a different viewHolder, reset immediately
            resetViewToInitialState(foregroundView, backgroundView)
        }
        
        // Reset the flags for next swipe
        isSwipeCompleted = false
        currentSwipedViewHolder = null
    }
    
    /**
     * Reset view to initial state immediately without animation
     */
    private fun resetViewToInitialState(foregroundView: android.view.View?, backgroundView: android.view.View?) {
        // Reset foreground view completely
        foregroundView?.let {
            it.translationX = 0f
            it.alpha = 1.0f
            it.scaleX = 1.0f
            it.scaleY = 1.0f
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                it.elevation = 0f
            }
        }
        
        // Reset background view completely
        backgroundView?.let {
            it.visibility = android.view.View.GONE
            it.alpha = 0f
            it.translationX = 0f
            it.scaleX = 1.0f
            it.scaleY = 1.0f
            
            // Reset delete icon scale and alpha
            val deleteIcon = it.findViewById<android.view.View>(com.example.mycall.R.id.btn_delete_swipe)
            deleteIcon?.let { icon ->
                icon.scaleX = 1f
                icon.scaleY = 1f
                icon.alpha = 1f
            }
        }
    }

    override fun getSwipeThreshold(viewHolder: RecyclerView.ViewHolder): Float {
        return 0.4f // Require 40% swipe to trigger delete (consistent with RecentsFragment)
    }

    override fun getSwipeEscapeVelocity(defaultValue: Float): Float {
        return defaultValue * 0.5f // Much slower velocity to trigger swipe for better control
    }
}
