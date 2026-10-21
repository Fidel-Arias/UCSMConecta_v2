package com.ucsm.conecta.ucsmconecta.presentationregistration.api.dto

import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.util.UUID

data class SwitchPresentationRegistrationRequest(

    @field:NotNull
    val presentationSessionCode: UUID,

    @field:Size(max = 255)
    val reason: String? = "Cambio de presentación"
)