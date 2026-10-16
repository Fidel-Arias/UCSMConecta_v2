package com.ucsm.conecta.ucsmconecta.location.api.dto

import java.time.Instant
import java.util.UUID

data class LocationResponse(

    val id: Long? = null,

    val code: UUID,

    val name: String,

    val description: String?,

    val capacity: Int?,

    val isActive: Boolean,

    val createdAt: Instant,

    val updatedAt: Instant?
)