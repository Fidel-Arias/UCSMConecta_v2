package com.ucsm.conecta.ucsmconecta.me.api.dto

import com.ucsm.conecta.ucsmconecta.presentationregistration.domain.CancellationSource
import com.ucsm.conecta.ucsmconecta.presentationregistration.domain.PresentationRegistrationStatus
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

data class MyRegistrationResponse(

    val code: UUID,

    val status: PresentationRegistrationStatus,

    val registeredAt: Instant,

    val cancelledAt: Instant?,

    val cancellationReason: String?,

    val cancellationSource: CancellationSource?,

    val session: SessionSummary
) {

    data class SessionSummary(
        val code: UUID,
        val presentation: PresentationSummary,
        val timeBlock: TimeBlockSummary,
        val location: LocationSummary
    )

    data class PresentationSummary(
        val code: UUID,
        val title: String,
        val description: String?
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