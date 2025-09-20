package com.example.mycall.ui.keypad

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.mycall.databinding.FragmentKeypadBinding

class KeypadFragment : Fragment() {

    private var _binding: FragmentKeypadBinding? = null

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val keypadViewModel =
            ViewModelProvider(this).get(KeypadViewModel::class.java)

        _binding = FragmentKeypadBinding.inflate(inflater, container, false)
        val root: View = binding.root

        val textView: TextView = binding.textKeypad
        keypadViewModel.text.observe(viewLifecycleOwner) {
            textView.text = it
        }
        return root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
