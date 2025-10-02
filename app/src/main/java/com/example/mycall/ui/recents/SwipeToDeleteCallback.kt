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
                    // Calculate the swipe limit - allow more swipe for better UX
                    val swipeLimit = itemView.width * 0.2f // 20% of item width
                    val clampedDx = kotlin.math.max(dX, -swipeLimit)
                    
                    // Apply easing function for smoother animation
                    val progress = abs(clampedDx) / swipeLimit
                    val easedProgress = easeOutQuart(progress)
                    val finalDx = -easedProgress * swipeLimit
                    
                    // Move the foreground view with eased animation
                    foregroundView.translationX = finalDx
                    
                    // Show background with fade-in effect
                    backgroundView?.let { bg ->
                        bg.visibility = android.view.View.VISIBLE
                        // Fade in background as user swipes
                        bg.alpha = (progress * 1.5f).coerceIn(0f, 1f)
                        
                        // Scale effect for delete icon
                        val deleteIcon = bg.findViewById<android.view.View>(com.example.mycall.R.id.btn_delete_swipe)
                        deleteIcon?.let { icon ->
                            val scale = 0.8f + (progress * 0.1f) // Scale from 0.8 to 1.2
                            icon.scaleX = scale
                            icon.scaleY = scale
                        }
                    }
                    
                    // Add subtle visual feedback to foreground
                    val alpha = 1.0f - (progress * 0.2f) // Slight fade
                    foregroundView.alpha = alpha.coerceIn(0.8f, 1.0f)
                    
                    // Add slight scale effect for depth
                    val scale = 1.0f - (progress * 0.02f) // Very subtle scale down
                    foregroundView.scaleY = scale.coerceIn(0.98f, 1.0f)
                    
                    // Add elevation effect
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                        foregroundView.elevation = progress * 8f // Max 8dp elevation
                    }
                } else {
                    // Reset to original position if swiping right
                    foregroundView.translationX = 0f
                    foregroundView.alpha = 1.0f
                    foregroundView.scaleY = 1.0f
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                        foregroundView.elevation = 0f
                    }
                    backgroundView?.visibility = android.view.View.GONE
                }
            }
        } else {
            super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
        }
    }
    
    // Easing function for smoother animation
    private fun easeOutQuart(t: Float): Float {
        return 1f - (1f - t).pow(4f)
    }

    override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
        super.clearView(recyclerView, viewHolder)
        
        // Only reset if swipe was cancelled (not completed)
        if (!isSwipeCompleted && currentSwipedViewHolder == viewHolder) {
            val foregroundView = viewHolder.itemView.findViewById<android.view.View>(com.example.mycall.R.id.foreground_layout)
            val backgroundView = viewHolder.itemView.findViewById<android.view.View>(com.example.mycall.R.id.background_layout)
            
            foregroundView?.let { fg ->
                // Animate back to original position smoothly with all effects
                fg.animate()
                    .translationX(0f)
                    .alpha(1.0f)
                    .scaleY(1.0f)
                    .setDuration(400) // Slower animation for better visibility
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
                        
                        // Reset delete icon scale
                        val deleteIcon = backgroundView?.findViewById<android.view.View>(com.example.mycall.R.id.btn_delete_swipe)
                        deleteIcon?.let { icon ->
                            icon.scaleX = 1f
                            icon.scaleY = 1f
                        }
                    }
                    .start()
            }
            
            // Animate background fade out
            backgroundView?.let { bg ->
                bg.animate()
                    .alpha(0f)
                    .setDuration(300)
                    .withEndAction {
                        bg.visibility = android.view.View.GONE
                    }
                    .start()
            }
        }
        
        // Reset the flags for next swipe
        isSwipeCompleted = false
        currentSwipedViewHolder = null
    }

    override fun getSwipeThreshold(viewHolder: RecyclerView.ViewHolder): Float {
        return 0.6f // Require 60% swipe to trigger delete (slower trigger)
    }

    override fun getSwipeEscapeVelocity(defaultValue: Float): Float {
        return defaultValue * 3 // Slower velocity to trigger swipe for better control
    }
}
