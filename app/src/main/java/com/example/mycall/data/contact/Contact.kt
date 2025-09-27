package com.example.mycall.data.contact

import java.io.Serializable

/**
 * Model để lưu thông tin liên lạc
 */
data class Contact(
    val id: Long,
    val displayName: String,
    val phoneNumber: String,
    val simId: Int,
    val simName: String,
    val photoUri: String? = null,
    val email: String? = null,
    val isFavorite: Boolean = false,
    val note: String? = null,
    val isEmergency: Boolean = false,
    val isBlocked: Boolean = false
) : Serializable {
    companion object {
        fun getDisplayPhoneNumber(phoneNumber: String): String {
            return phoneNumber.replace(Regex("[^0-9+]"), "")
        }
        
        fun getInitials(displayName: String): String {
            val words = displayName.trim().split("\\s+".toRegex())
            return when {
                words.isEmpty() -> "?"
                words.size == 1 -> words[0].take(1).uppercase()
                else -> "${words[0].take(1)}${words.last().take(1)}".uppercase()
            }
        }
    }
}
