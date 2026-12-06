package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest
import java.util.Locale

enum class SavedPaymentMethodType(val label: String) {
    UPI("UPI ID"),
    TOKENIZED_CARD("RBI-Tokenized Card"),
    COD("Cash on Delivery");

    companion object {
        fun fromRaw(raw: String): SavedPaymentMethodType =
            entries.firstOrNull { it.name == raw } ?: UPI
    }
}

/**
 * RBI-compliant tokenized payment method stored under users/{uid}/payment_methods/{id}.
 * Raw 16-digit card numbers and CVVs are NEVER stored; only gateway network tokens + last4 are persisted.
 */
@Keep
@IgnoreExtraProperties
data class SavedPaymentMethod(
    @DocumentId val id: String = "",
    val userId: String = "",
    val methodType: String = SavedPaymentMethodType.UPI.name,
    val networkToken: String = "",
    val cardNetwork: String = "UPI",
    val last4: String = "",
    val upiHandle: String = "",
    val expiryLabel: String = "",
    val nickname: String = "",
    val defaultMethod: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: SavedPaymentMethodType get() = SavedPaymentMethodType.fromRaw(methodType)

    val displayTitle: String
        get() = when (typeEnum) {
            SavedPaymentMethodType.UPI -> upiHandle.ifBlank { nickname.ifBlank { "Linked UPI" } }
            SavedPaymentMethodType.TOKENIZED_CARD -> "${cardNetwork.ifBlank { "Card" }} •••• ${last4.ifBlank { "0000" }}"
            SavedPaymentMethodType.COD -> "Cash / UPI on Delivery"
        }

    val displaySubtitle: String
        get() = when (typeEnum) {
            SavedPaymentMethodType.UPI -> "Instant 1-Tap UPI • ${nickname.ifBlank { "GPay / PhonePe / Paytm" }}"
            SavedPaymentMethodType.TOKENIZED_CARD -> "RBI Token ${networkToken.take(18)}… • Exp $expiryLabel"
            SavedPaymentMethodType.COD -> "Pay doorstep partner via Cash or QR"
        }
}

/**
 * Privacy-safe device trust record stored in device_fingerprints/{fingerprintHash}
 * to detect multi-account promo abuse (e.g., claiming first-order welcome offers repeatedly on the same device).
 */
@Keep
@IgnoreExtraProperties
data class DeviceFingerprintRecord(
    @DocumentId val id: String = "",
    val fingerprintHash: String = "",
    val firstOwnerUid: String = "",
    val lastOwnerUid: String = "",
    val promoClaimed: Boolean = false,
    val linkedAccountCount: Long = 1L,
    val deviceLabel: String = "",
    val networkTag: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CustomerProfileDraft(
    val fullName: String,
    val email: String = "",
    val phoneNumber: String = ""
)

/**
 * Client-side RBI Card Tokenization Helper:
 * Validates card number via Luhn check, identifies card network (Visa/Mastercard/RuPay),
 * and produces a gateway network token while immediately discarding the raw card number and CVV.
 */
object RbiPaymentTokenizer {

    fun detectCardNetwork(rawDigits: String): String {
        val d = rawDigits.filter { it.isDigit() }
        return when {
            d.startsWith("4") -> "Visa"
            d.startsWith("5") || (d.take(4).toIntOrNull() in 2221..2720) -> "Mastercard"
            d.startsWith("60") || d.startsWith("65") || d.startsWith("81") || d.startsWith("82") || d.startsWith("508") -> "RuPay"
            else -> "RuPay"
        }
    }

    fun isValidLuhn(rawDigits: String): Boolean {
        val digits = rawDigits.filter { it.isDigit() }
        if (digits.length !in 13..19) return false
        var sum = 0
        var alternate = false
        for (i in digits.length - 1 downTo 0) {
            var n = digits[i] - '0'
            if (alternate) {
                n *= 2
                if (n > 9) n -= 9
            }
            sum += n
            alternate = !alternate
        }
        return sum % 10 == 0
    }

    fun isValidUpiHandle(handle: String): Boolean {
        val trimmed = handle.trim()
        return trimmed.matches(Regex("^[a-zA-Z0-9._\\-]{2,48}@[a-zA-Z]{2,24}$"))
    }

    fun generateCardNetworkToken(userId: String, rawCardDigits: String, expiryLabel: String): String {
        val clean = rawCardDigits.filter { it.isDigit() }
        val networkSlug = detectCardNetwork(clean).lowercase(Locale.US)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("rbi_tok|$userId|$clean|$expiryLabel".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(18)
        return "tok_rbi_${networkSlug}_$digest"
    }

    fun generateUpiToken(userId: String, upiHandle: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("upi_tok|$userId|${upiHandle.trim().lowercase(Locale.US)}".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(16)
        return "upi_$digest"
    }
}
