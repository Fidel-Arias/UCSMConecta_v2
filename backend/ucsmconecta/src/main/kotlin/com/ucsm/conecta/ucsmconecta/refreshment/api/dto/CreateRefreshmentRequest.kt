package com.ucsm.conecta.ucsmconecta.refreshment.api.dto

import jakarta.validation.constraints.NotNull
import java.util.UUID

data class CreateRefreshmentRequest(

    @field:NotNull
    val participantCongressCode: UUID
)