package com.ucsm.conecta.ucsmconecta.presentationregistration.api.websocket

import java.time.Instant
import java.util.UUID

data class PresentationRegistrationSocketEvent(
    val type: String,
    val congressCode: UUID,
    val sessionCode: UUID,
    val registeredCount: Int = 0,
    val capacity: Int? = null,
    val registrationCode: UUID? = null,
    val attendanceCode: UUID? = null,
    val attendedAt: Instant? = null,
    val occurredAt: Instant = Instant.now()
)
