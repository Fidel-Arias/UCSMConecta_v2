package com.ucsm.conecta.ucsmconecta.academic.professionalschool.api.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class CreateProfessionalSchoolRequest(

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
    val schoolKey: String,

    @field:NotBlank
    @field:Size(
        min = 3,
        max = 150
    )
    val name: String
)