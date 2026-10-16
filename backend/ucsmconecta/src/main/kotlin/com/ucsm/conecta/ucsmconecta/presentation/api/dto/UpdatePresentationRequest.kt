package com.ucsm.conecta.ucsmconecta.presentation.api.dto

import jakarta.validation.constraints.Size

data class UpdatePresentationRequest(

    @field:Size(
        min = 3,
        max = 255
    )
    val title: String? = null,

    val description: String? = null,

    val isActive: Boolean? = null
)