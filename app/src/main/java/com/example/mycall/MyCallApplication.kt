package com.example.mycall

import android.app.Application
import com.example.mycall.utils.ThemeHelper
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.ktx.Firebase

class MyCallApplication : Application() {
    
    // Firebase Analytics instance
    private lateinit var analytics: FirebaseAnalytics
    
    override fun onCreate() {
        super.onCreate()
        
        // Khởi tạo Firebase
        FirebaseApp.initializeApp(this)
        
        // Khởi tạo Analytics
        analytics = Firebase.analytics
        
        // Áp dụng theme đã lưu khi app khởi động
        ThemeHelper.applyTheme(this)
    }
}

