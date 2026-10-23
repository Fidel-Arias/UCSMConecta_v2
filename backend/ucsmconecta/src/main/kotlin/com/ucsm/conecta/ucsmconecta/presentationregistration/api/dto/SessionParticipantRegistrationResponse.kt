package com.ucsm.conecta.ucsmconecta.presentationregistration.api.dto

import com.ucsm.conecta.ucsmconecta.presentationregistration.domain.CancellationSource
import com.ucsm.conecta.ucsmconecta.presentationregistration.domain.PresentationRegistrationStatus
import java.time.Instant
import java.util.UUID

data class SessionParticipantRegistrationResponse(

    val code: UUID,

    val status:
    PresentationRegistrationStatus,

    val registeredAt: Instant,

    val cancelledAt: Instant?,

    val cancellationReason: String?,

    val cancellationSource:
    CancellationSource?,

    val hasAttended: Boolean,

    val attendanceTime: Instant?,

    val canCancel: Boolean,

    val participant: ParticipantSummary

) {

    data class ParticipantSummary(
        val participantCongressCode: UUID,
        val participantCode: UUID,
        val personCode: UUID,
        val documentNumber: String,
        val fullName: String,
        val email: String?,
        val participantTypeName: String,
        val professionalSchoolName: String?
    )
}
