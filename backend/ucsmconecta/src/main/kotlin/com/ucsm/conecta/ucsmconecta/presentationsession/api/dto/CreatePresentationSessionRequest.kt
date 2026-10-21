package com.ucsm.conecta.ucsmconecta.presentationsession.api.dto

import jakarta.validation.constraints.NotNull
import java.util.UUID

data class CreatePresentationSessionRequest(

    @field:NotNull
    val presentationCode: UUID,

    @field:NotNull
    val timeBlockCode: UUID,

    @field:NotNull
    val locationCode: UUID
)