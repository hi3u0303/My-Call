package com.example.mycall.ui.keypad

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mycall.R

class KeypadAdapter(
    private val onButtonClick: (String) -> Unit
) : RecyclerView.Adapter<KeypadAdapter.KeypadViewHolder>() {
    
    data class KeypadButton(
        val id: String,
        val text: String,
        val subText: String? = null,
        val type: ButtonType = ButtonType.NUMBER
    )
    
    enum class ButtonType { NUMBER, STAR, HASH, ZERO }
    
    private val buttons = listOf(
        KeypadButton("1", "1"),
        KeypadButton("2", "2", "ABC"),
        KeypadButton("3", "3", "DEF"),
        KeypadButton("4", "4", "GHI"),
        KeypadButton("5", "5", "JKL"),
        KeypadButton("6", "6", "MNO"),
        KeypadButton("7", "7", "PQRS"),
        KeypadButton("8", "8", "TUV"),
        KeypadButton("9", "9", "WXYZ"),
        KeypadButton("*", "*"),
        KeypadButton("0", "0", "+"),
        KeypadButton("#", "#")
    )
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): KeypadViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_keypad_button, parent, false)
        return KeypadViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: KeypadViewHolder, position: Int) {
        holder.bind(buttons[position])
    }
    
    override fun getItemCount() = buttons.size
    
    inner class KeypadViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val frameLayout: FrameLayout = itemView.findViewById(R.id.frame_button)
        private val textMain: TextView = itemView.findViewById(R.id.text_main)
        private val textSub: TextView = itemView.findViewById(R.id.text_sub)
        private val linearLayout: LinearLayout = itemView.findViewById(R.id.linear_content)
        
        fun bind(button: KeypadButton) {
            textMain.text = button.text
            textSub.text = button.subText
            textSub.visibility = if (button.subText != null) View.VISIBLE else View.GONE
            
            frameLayout.setOnClickListener { 
                onButtonClick(button.id) 
            }
        }
    }
}
