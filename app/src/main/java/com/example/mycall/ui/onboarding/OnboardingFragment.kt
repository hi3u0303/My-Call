package com.example.mycall.ui.onboarding

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.mycall.R
import com.example.mycall.databinding.FragmentOnboardingBinding

class OnboardingFragment : Fragment() {

    private var _binding: FragmentOnboardingBinding? = null
    private val binding get() = _binding!!
    
    private var pagePosition: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            pagePosition = it.getInt(ARG_POSITION, 0)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOnboardingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupContent()
    }

    private fun setupContent() {
        when (pagePosition) {
            0 -> {
                binding.frameBackground.setBackgroundResource(android.R.color.transparent)
                binding.ivOnboarding.setImageResource(R.drawable.onboard1)
                binding.tvTitle.text = getString(R.string.onboarding_title_1)
                binding.tvDescription.text = getString(R.string.onboarding_description_1)
            }
            1 -> {
                binding.frameBackground.setBackgroundResource(android.R.color.transparent)
                binding.ivOnboarding.setImageResource(R.drawable.onboard2)
                binding.tvTitle.text = getString(R.string.onboarding_title_2)
                binding.tvDescription.text = getString(R.string.onboarding_description_2)
            }
            2 -> {
                binding.frameBackground.setBackgroundResource(android.R.color.transparent)
                binding.ivOnboarding.setImageResource(R.drawable.onboard3)
                binding.tvTitle.text = getString(R.string.onboarding_title_3)
                binding.tvDescription.text = getString(R.string.onboarding_description_3)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_POSITION = "position"

        fun newInstance(position: Int): OnboardingFragment {
            return OnboardingFragment().apply {
                arguments = Bundle().apply {
                    putInt(ARG_POSITION, position)
                }
            }
        }
    }
}

