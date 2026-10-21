package com.ucsm.conecta.ucsmconecta.me.api.dto

import com.ucsm.conecta.ucsmconecta.attendance.domain.AttendanceStatus
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

data class MyAttendanceResponse(

    val code: UUID,

    val status: AttendanceStatus,

    val attendedAt: Instant,

    val cancelledAt: Instant?,

    val registration: RegistrationSummary

) {

    data class RegistrationSummary(
        val code: UUID,
        val session: SessionSummary
    )

    data class SessionSummary(
        val code: UUID,
        val presentation: PresentationSummary,
        val timeBlock: TimeBlockSummary,
        val location: LocationSummary
    )

    data class PresentationSummary(
        val code: UUID,
        val title: String
    )

    data class TimeBlockSummary(
        val code: UUID,
        val date: LocalDate,
        val startTime: LocalTime,
        val endTime: LocalTime
    )

    data class LocationSummary(
        val code: UUID,
        val name: String
    )
}