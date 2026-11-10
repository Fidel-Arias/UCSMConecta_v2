package com.ucsm.conecta.ucsmconecta.credentialmail.api.dto

import java.time.Instant
import java.util.UUID

enum class CredentialMailStatus { PENDING, SENDING, SENT, FAILED }

data class MailProviderQuotaResponse(
    val key: String,
    val name: String,
    val dailyLimit: Int,
    val sentToday: Int,
    val enabled: Boolean
)

data class CredentialMailSummaryResponse(
    val total: Int,
    val pending: Int,
    val sending: Int,
    val sent: Int,
    val failed: Int,
    val providers: List<MailProviderQuotaResponse>
)

data class CredentialMailItemResponse(
    val registrationCode: UUID,
    val fullName: String,
    val documentNumber: String,
    val email: String?,
    val status: CredentialMailStatus,
    val provider: String?,
    val attempts: Int,
    val lastError: String?,
    val sentAt: Instant?
)

data class SendCredentialMailsRequest(
    /** Sin códigos: envía a todos los pendientes hasta agotar la cuota de hoy. */
    val registrationCodes: List<UUID>? = null,
    /** Reintenta solo los fallidos. */
    val onlyFailed: Boolean? = null
)

data class SendCredentialMailsResponse(
    val queued: Int,
    val remainingToday: Int
)

data class MailProviderCheckResponse(
    val ok: Boolean,
    val message: String
)
