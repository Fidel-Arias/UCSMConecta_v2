package com.ucsm.conecta.ucsmconecta.participantcongress.api.dto

import com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus
import java.time.Instant
import java.util.UUID

data class ParticipantCongressResponse(

    val code: UUID,

    val status:
    ParticipantCongressStatus,

    val registeredAt:
    Instant,

    val updatedAt:
    Instant?,

    val qrConfigured:
    Boolean,

    val participant:
    ParticipantSummary,

    val congress:
    CongressSummary

) {

    data class ParticipantSummary(

        val code: UUID,

        val personCode: UUID,

        val fullName: String,

        val documentNumber: String,

        val email: String?,

        val participantType: String,

        val professionalSchoolCode: UUID,

        val professionalSchoolKey: String
    )

    data class CongressSummary(

        val code: UUID,

        val acronym: String,

        val name: String,

        val professionalSchoolCode: UUID,

        val professionalSchoolKey: String
    )
}