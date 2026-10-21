package com.ucsm.conecta.ucsmconecta.presentation.api.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class CreatePresentationRequest(

    @field:NotBlank
    @field:Size(
        min = 3,
        max = 255
    )
    val title: String,

    val description: String? = null
)