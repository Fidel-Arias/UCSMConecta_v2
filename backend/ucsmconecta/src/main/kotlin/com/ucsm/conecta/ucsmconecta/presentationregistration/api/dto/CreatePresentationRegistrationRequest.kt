package com.ucsm.conecta.ucsmconecta.presentationregistration.api.dto

import jakarta.validation.constraints.NotNull
import java.util.UUID

data class CreatePresentationRegistrationRequest(

    @field:NotNull
    val presentationSessionCode: UUID
)