package com.example.mycall.ui.recents

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.constraintlayout.motion.widget.MotionLayout
import com.example.mycall.R

class SegmentedControl @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private var motionLayout: MotionLayout
    private var highlightView: View
    private var textAll: TextView
    private var textMissed: TextView
    
    private var onSelectionChanged: ((Int) -> Unit)? = null
    private var currentSelection = 0

    init {
        LayoutInflater.from(context).inflate(R.layout.custom_segmented_control, this, true)
        
        motionLayout = findViewById(R.id.motion_layout_segmented)
        highlightView = findViewById(R.id.highlight_view)
        textAll = findViewById(R.id.text_all)
        textMissed = findViewById(R.id.text_missed)
        
        setupClickListeners()
    }
    
    private fun setupClickListeners() {
        textAll.setOnClickListener {
            selectTab(0)
        }
        
        textMissed.setOnClickListener {
            selectTab(1)
        }
    }
    
    fun selectTab(index: Int) {
        if (currentSelection == index) return
        
        currentSelection = index
        
        // Animate to new position
        when (index) {
            0 -> motionLayout.transitionToStart()
            1 -> motionLayout.transitionToEnd()
        }
        
        // Update text colors
        updateTextColors()
        
        // Notify listener
        onSelectionChanged?.invoke(index)
    }
    
    private fun updateTextColors() {
        val selectedColor = context.getColor(android.R.color.black)
        val unselectedColor = context.getColor(android.R.color.darker_gray)
        
        textAll.setTextColor(if (currentSelection == 0) selectedColor else unselectedColor)
        textMissed.setTextColor(if (currentSelection == 1) selectedColor else unselectedColor)
    }
    
    fun setOnSelectionChangedListener(listener: (Int) -> Unit) {
        onSelectionChanged = listener
    }
    
    fun getCurrentSelection(): Int = currentSelection
}
