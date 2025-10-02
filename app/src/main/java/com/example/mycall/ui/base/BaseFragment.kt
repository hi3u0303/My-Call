package com.example.mycall.ui.base

import android.os.Bundle
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.example.mycall.MainActivity
import com.example.mycall.utils.BottomNavigationUtils

/**
 * Base fragment class that handles system navigation bar and bottom navigation spacing
 */
abstract class BaseFragment : Fragment() {
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupSystemWindowInsets(view)
    }
    
    /**
     * Setup system window insets for the fragment
     */
    private fun setupSystemWindowInsets(view: View) {
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, windowInsets ->
            val systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            val navigationBars = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars())
            
            // Get the main content view that needs bottom margin adjustment
            val mainContentView = getMainContentView()
            mainContentView?.let { contentView ->
                adjustBottomMarginForSystemBars(contentView, systemBars, navigationBars)
            }
            
            windowInsets
        }
    }
    
    /**
     * Adjust bottom margin for system navigation bar
     */
    private fun adjustBottomMarginForSystemBars(
        view: View,
        systemBars: androidx.core.graphics.Insets,
        navigationBars: androidx.core.graphics.Insets
    ) {
        val context = requireContext()
        val baseBottomMargin = BottomNavigationUtils.getFragmentBottomMargin(context)
        
        // Calculate additional spacing needed for system navigation bar
        val systemBottomInset = maxOf(systemBars.bottom, navigationBars.bottom)
        val totalBottomMargin = baseBottomMargin + systemBottomInset
        
        // Apply the calculated margin
        val layoutParams = view.layoutParams as? android.view.ViewGroup.MarginLayoutParams
        layoutParams?.let {
            it.bottomMargin = totalBottomMargin
            view.layoutParams = it
        }
    }
    
    /**
     * Get the main content view that needs bottom margin adjustment
     * Override this in child fragments to specify which view should be adjusted
     */
    protected abstract fun getMainContentView(): View?
    
    /**
     * Get the bottom navigation view from MainActivity
     */
    protected fun getBottomNavigationView() = (activity as? MainActivity)?.getBottomNavigationView()
}
