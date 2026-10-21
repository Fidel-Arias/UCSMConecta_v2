package com.ucsm.conecta.ucsmconecta.timeblock.api.dto

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

data class TimeBlockResponse(

    val id: Long? = null,

    val code: UUID,

    val startTime: LocalTime,

    val endTime: LocalTime,

    val isActive: Boolean,

    val conferenceDay: ConferenceDaySummary,

    val createdAt: Instant,

    val updatedAt: Instant?

) {

    data class ConferenceDaySummary(
        val code: UUID,
        val date: LocalDate
    )
}