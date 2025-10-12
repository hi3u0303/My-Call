package com.example.mycall

import android.app.Application
import com.example.mycall.utils.ThemeHelper
import com.example.mycall.utils.AnalyticsHelper
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.ktx.Firebase

class MyCallApplication : Application() {
    
    // Firebase Analytics instance
    private lateinit var analytics: FirebaseAnalytics
    
    override fun onCreate() {
        super.onCreate()
        
        try {
            // Khởi tạo Firebase
            FirebaseApp.initializeApp(this)
            
            // Khởi tạo Analytics
            analytics = Firebase.analytics
            
            // Khởi tạo AnalyticsHelper (bao gồm Crashlytics)
            AnalyticsHelper.init(this)
            
            // Log app start
            AnalyticsHelper.logCrashMessage("App started successfully")
            AnalyticsHelper.setCustomKey("app_version", "2.0")
            
            // Áp dụng theme đã lưu khi app khởi động
            ThemeHelper.applyTheme(this)
        } catch (e: Exception) {
            // Log critical initialization error
            android.util.Log.e("MyCallApplication", "Critical initialization error", e)
            // Attempt to log to Crashlytics if initialized
            try {
                AnalyticsHelper.logException(e)
            } catch (ignored: Exception) {
                // Crashlytics not initialized yet
            }
        }
    }
}

