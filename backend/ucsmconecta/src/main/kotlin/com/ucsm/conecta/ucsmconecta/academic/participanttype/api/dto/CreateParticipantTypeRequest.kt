package com.ucsm.conecta.ucsmconecta.academic.participanttype.api.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class CreateParticipantTypeRequest(

    @field:NotBlank
    @field:Size(
        min = 2,
        max = 50
    )
    @field:Pattern(
        regexp = "^[A-Za-z0-9_-]+$",
        message =
            "La clave solo puede contener letras, números, guiones y guiones bajos"
    )
    val typeKey: String,

    @field:NotBlank
    @field:Size(
        min = 2,
        max = 100
    )
    val description: String
)