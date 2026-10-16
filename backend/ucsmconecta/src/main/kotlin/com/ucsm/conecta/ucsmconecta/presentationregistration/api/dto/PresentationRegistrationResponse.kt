package com.ucsm.conecta.ucsmconecta.presentationregistration.api.dto

import com.ucsm.conecta.ucsmconecta.presentationregistration.domain.CancellationSource
import com.ucsm.conecta.ucsmconecta.presentationregistration.domain.PresentationRegistrationStatus
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

data class PresentationRegistrationResponse(

    val code: UUID,

    val status:
    PresentationRegistrationStatus,

    val registeredAt: Instant,

    val cancelledAt: Instant?,

    val cancellationReason: String?,

    val cancellationSource:
    CancellationSource?,

    val participantCongressCode: UUID,

    val session: SessionSummary

) {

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