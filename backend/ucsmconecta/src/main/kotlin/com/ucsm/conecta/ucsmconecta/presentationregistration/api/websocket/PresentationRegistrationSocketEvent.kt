package com.ucsm.conecta.ucsmconecta.presentationregistration.api.websocket

import java.time.Instant
import java.util.UUID

data class PresentationRegistrationSocketEvent(
    val type: String,
    val congressCode: UUID,
    val sessionCode: UUID,
    val registeredCount: Int,
    val capacity: Int?,
    val occurredAt: Instant = Instant.now()
)
