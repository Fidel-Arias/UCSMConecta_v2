package com.ucsm.conecta.ucsmconecta.me.api.dto

import com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class MeCongressResponse(

    val participantCongressCode: UUID,

    val status:
    ParticipantCongressStatus,

    val registeredAt:
    Instant,

    val congress:
    CongressSummary
) {

    data class CongressSummary(
        val code: UUID,
        val acronym: String,
        val name: String,
        val startDate: LocalDate,
        val endDate: LocalDate,
        val isActive: Boolean
    )
}