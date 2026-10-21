package com.ucsm.conecta.ucsmconecta.presentationsession.api.dto

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

data class PresentationSessionResponse(

    val code: UUID,

    val isActive: Boolean,

    val presentation:
    PresentationSummary,

    val timeBlock:
    TimeBlockSummary,

    val location:
    LocationSummary,

    val registeredCount: Int = 0,

    val createdAt: Instant,

    val updatedAt: Instant?

) {

    data class PresentationSummary(
        val code: UUID,
        val title: String
    )

    data class TimeBlockSummary(
        val id: Long? = null,
        val code: UUID,
        val conferenceDayCode: UUID,
        val date: LocalDate,
        val startTime: LocalTime,
        val endTime: LocalTime
    )

    data class LocationSummary(
        val code: UUID,
        val name: String,
        val capacity: Int?
    )
}