package com.example.mycall.ui.keypad

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

class KeypadViewModel : ViewModel() {

    private val _text = MutableLiveData<String>().apply {
        value = "This is Keypad Fragment"
    }
    val text: LiveData<String> = _text
}
