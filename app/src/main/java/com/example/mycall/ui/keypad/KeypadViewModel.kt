package com.example.mycall.ui.keypad

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

class KeypadViewModel : ViewModel() {

    private val _text = MutableLiveData<String>().apply {
        value = "This is Keypad Fragment"
    }
    val text: LiveData<String> = _text
    
    // Lưu trữ số điện thoại để khôi phục khi quay lại fragment
    private val _phoneNumber = MutableLiveData<String>().apply {
        value = ""
    }
    val phoneNumber: LiveData<String> = _phoneNumber
    
    /**
     * Lưu số điện thoại vào ViewModel
     */
    fun setPhoneNumber(phoneNumber: String) {
        _phoneNumber.value = phoneNumber
    }
    
    /**
     * Lấy số điện thoại từ ViewModel
     */
    fun getPhoneNumber(): String {
        return _phoneNumber.value ?: ""
    }
}
