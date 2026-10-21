package com.ucsm.conecta.ucsmconecta.conferenceday.api.dto

import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class ConferenceDayResponse(

    val code: UUID,

    val date: LocalDate,

    val isActive: Boolean,

    val congress: CongressSummary,

    val createdAt: Instant,

    val updatedAt: Instant?

) {

    data class CongressSummary(
        val code: UUID,
        val acronym: String,
        val name: String
    )
}