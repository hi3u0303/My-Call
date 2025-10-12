package com.example.mycall.data.contact

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * Model để lưu thông tin liên lạc
 */
@Parcelize
data class Contact(
    val id: Long,
    val displayName: String,
    val phoneNumber: String,
    val phoneNumbers: List<String> = listOf(),
    val simId: Int,
    val simName: String,
    val photoUri: String? = null,
    val email: String? = null,
    val isFavorite: Boolean = false,
    val note: String? = null,
    val isEmergency: Boolean = false,
    val isBlocked: Boolean = false
) : Parcelable {
    
    /**
     * Lấy tất cả số điện thoại (nếu phoneNumbers rỗng thì dùng phoneNumber)
     */
    fun getAllPhoneNumbers(): List<String> {
        return if (phoneNumbers.isNotEmpty()) {
            phoneNumbers
        } else {
            listOf(phoneNumber)
        }
    }
    
    companion object {
        fun getDisplayPhoneNumber(phoneNumber: String): String {
            return phoneNumber.replace(Regex("[^0-9+]"), "")
        }
        
        fun getInitials(displayName: String): String {
            // Lọc chỉ chữ cái thường và số, loại bỏ ký tự đặc biệt
            val cleanName = displayName.trim().replace(Regex("[^a-zA-Z0-9\\s]"), " ")
            val words = cleanName.split("\\s+".toRegex()).filter { it.isNotEmpty() }
            
            return when {
                words.isEmpty() -> "?"
                words.size == 1 -> {
                    val firstWord = words[0]
                    if (firstWord.isNotEmpty()) {
                        firstWord.take(1).uppercase()
                    } else {
                        "?"
                    }
                }
                else -> {
                    val firstWord = words[0]
                    val lastWord = words.last()
                    if (firstWord.isNotEmpty() && lastWord.isNotEmpty()) {
                        "${firstWord.take(1)}${lastWord.take(1)}".uppercase()
                    } else if (firstWord.isNotEmpty()) {
                        firstWord.take(1).uppercase()
                    } else {
                        "?"
                    }
                }
            }
        }
    }
}
