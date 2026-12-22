package com.example.core.payments.autopay

import com.squareup.moshi.JsonClass

enum class AutoPayMethod(val displayName: String) {
    BKASH("bKash"),
    NAGAD("Nagad"),
    UPAY("Upay"),
    ROCKET("Rocket");

    companion object {
        fun fromRaw(raw: String?): AutoPayMethod? = when (raw?.trim()?.uppercase()) {
            "BKASH" -> BKASH
            "NAGAD" -> NAGAD
            "UPAY" -> UPAY
            "ROCKET", "DBBL" -> ROCKET
            else -> null
        }
    }
}

data class ParsedAutoPaySms(
    val method: AutoPayMethod,
    val senderId: String,
    val amountBdt: Double,
    val senderMobile: String,
    val trxId: String,
    val rawBody: String,
    val timestampMs: Long
)

@JsonClass(generateAdapter = true)
data class AutoPaySubmitRequest(
    val method: String,
    val amountBdt: Double,
    val senderMobile: String,
    val trxId: String,
    val purpose: String = "DEPOSIT"
)

@JsonClass(generateAdapter = true)
data class AutoPayRequestItem(
    val id: String = "",
    val uid: String = "",
    val userName: String = "",
    val method: String = "",
    val amountBdt: Double = 0.0,
    val feeBdt: Double = 0.0,
    val expectedTotalBdt: Double = 0.0,
    val senderMobile: String = "",
    val trxId: String = "",
    val purpose: String = "DEPOSIT",
    val status: String = "PENDING",
    val matchedSmsId: String? = null,
    val creditedBdt: Double = 0.0,
    val verifiedAtIso: String? = null,
    val createdAtIso: String = "",
    val createdAtMs: Long = 0L
)

@JsonClass(generateAdapter = true)
data class AutoPaySubmitResponse(
    val request: AutoPayRequestItem,
    val verified: Boolean = false,
    val profile: com.example.domain.model.UserProfile? = null
)

@JsonClass(generateAdapter = true)
data class AutoPaySecretStatus(
    val configured: Boolean = false,
    val envConfigured: Boolean = false,
    val updatedAtIso: String = ""
)

@JsonClass(generateAdapter = true)
data class AutoPaySecretRotateResponse(
    val secretKey: String = "",
    val updatedAtIso: String = ""
)

@JsonClass(generateAdapter = true)
data class AutoPayAdminReviewRequest(
    val requestId: String,
    val action: String // "APPROVE" | "REJECT"
)
