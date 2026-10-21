package com.ucsm.conecta.ucsmconecta.presentationregistration.application.event

import java.util.UUID

data class PresentationRegistrationChangedEvent(
    val type: String,
    val congressCode: UUID,
    val sessionCode: UUID,
    val registeredCount: Int,
    val capacity: Int?
)
