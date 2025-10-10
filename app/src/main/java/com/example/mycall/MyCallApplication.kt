package com.example.mycall

import android.app.Application
import com.example.mycall.utils.ThemeHelper

class MyCallApplication : Application() {
    
    override fun onCreate() {
        super.onCreate()
        
        // Áp dụng theme đã lưu khi app khởi động
        ThemeHelper.applyTheme(this)
    }
}

