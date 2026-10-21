package com.ucsm.conecta.ucsmconecta.academic.participanttype.api.dto

import java.time.Instant
import java.util.UUID

data class ParticipantTypeResponse(

    val code: UUID,

    val typeKey: String,

    val description: String,

    val isActive: Boolean,

    val createdAt: Instant,

    val updatedAt: Instant?,

    /** Identificador numérico, requerido por el registro de participantes desde la app de colaboradores. */
    val id: Long? = null
)