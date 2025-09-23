package com.example.mycall.data.contact

data class ContactSearchResult(
    val id: Long,
    val name: String,
    val phoneNumber: String,
    val displayName: String = name,
    val photoUri: String? = null
)
