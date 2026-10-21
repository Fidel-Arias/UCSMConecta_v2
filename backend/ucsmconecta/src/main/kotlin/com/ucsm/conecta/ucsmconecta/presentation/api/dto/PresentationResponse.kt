package com.ucsm.conecta.ucsmconecta.presentation.api.dto

import java.time.Instant
import java.util.UUID

data class PresentationResponse(

    val code: UUID,

    val title: String,

    val description: String?,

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