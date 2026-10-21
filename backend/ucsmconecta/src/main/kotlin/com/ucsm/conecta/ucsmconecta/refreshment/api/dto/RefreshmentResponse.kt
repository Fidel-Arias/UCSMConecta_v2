package com.ucsm.conecta.ucsmconecta.refreshment.api.dto

import com.ucsm.conecta.ucsmconecta.refreshment.domain.RefreshmentStatus
import java.time.Instant
import java.util.UUID

data class RefreshmentResponse(

    val code: UUID,

    val status: RefreshmentStatus,

    val deliveredAt: Instant,

    val cancelledAt: Instant?,

    val cancellationReason: String?,

    val participant: ParticipantSummary,

    val consumption: ConsumptionSummary

) {

    data class ParticipantSummary(
        val participantCongressCode: UUID,
        val participantCode: UUID,
        val personCode: UUID,
        val fullName: String,
        val documentNumber: String
    )

    data class ConsumptionSummary(
        val deliveredToday: Long,
        val dailyLimit: Int,
        val deliveredTotal: Long,
        val totalLimit: Int
    )
}