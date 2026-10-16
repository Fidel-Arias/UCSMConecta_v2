package com.ucsm.conecta.ucsmconecta.academic.academicdegree.api.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class CreateAcademicDegreeRequest(

    @field:NotBlank
    @field:Size(
        min = 2,
        max = 30
    )
    @field:Pattern(
        regexp = "^[A-Za-z0-9_-]+$",
        message =
            "La clave solo puede contener letras, números, guiones y guiones bajos"
    )
    val degreeKey: String,

    @field:NotBlank
    @field:Size(
        min = 2,
        max = 100
    )
    val description: String
)