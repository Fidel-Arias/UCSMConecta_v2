package com.ucsm.conecta.ucsmconecta.participantcongress.api.dto

import jakarta.validation.constraints.NotNull
import java.util.UUID

data class RegisterParticipantRequest(

    @field:NotNull
    val participantCode: UUID
)