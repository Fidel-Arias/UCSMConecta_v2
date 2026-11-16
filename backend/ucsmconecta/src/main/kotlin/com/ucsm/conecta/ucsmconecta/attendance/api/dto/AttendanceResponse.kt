package com.ucsm.conecta.ucsmconecta.attendance.api.dto

import com.ucsm.conecta.ucsmconecta.attendance.domain.AttendanceCancellationSource
import com.ucsm.conecta.ucsmconecta.attendance.domain.AttendanceStatus
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

data class AttendanceResponse(

    val code: UUID,

    val status: AttendanceStatus,

    val attendedAt: Instant,

    val cancelledAt: Instant?,

    val cancellationReason: String?,

    val cancellationSource:
    AttendanceCancellationSource?,

    val registration:
    RegistrationSummary,

    /** Solo se calcula en el listado del panel (una consulta por página). */
    val hasVote: Boolean = false

) {

    data class RegistrationSummary(
        val code: UUID,
        val participant:
        ParticipantSummary,
        val session:
        SessionSummary
    )

    data class ParticipantSummary(
        val participantCongressCode: UUID,
        val participantCode: UUID,
        val personCode: UUID,
        val fullName: String,
        val documentNumber: String
    )

    data class SessionSummary(
        val code: UUID,
        val presentation:
        PresentationSummary,
        val timeBlock:
        TimeBlockSummary,
        val location:
        LocationSummary
    )

    data class PresentationSummary(
        val code: UUID,
        val title: String
    )

    data class TimeBlockSummary(
        val code: UUID,
        val conferenceDayCode: UUID,
        val date: LocalDate,
        val startTime: LocalTime,
        val endTime: LocalTime
    )

    data class LocationSummary(
        val code: UUID,
        val name: String
    )
}