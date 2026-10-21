package com.ucsm.conecta.ucsmconecta.location.api.dto

import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class CreateLocationRequest(

    @field:NotBlank
    @field:Size(
        min = 2,
        max = 255
    )
    val name: String,

    @field:Size(
        max = 255
    )
    val description: String? = null,

    @field:Min(
        value = 1,
        message = "La capacidad debe ser mayor que cero"
    )
    val capacity: Int? = null
)