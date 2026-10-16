package com.ucsm.conecta.ucsmconecta.presentationregistration.api.dto

import jakarta.validation.constraints.Size

data class CancelPresentationRegistrationRequest(

    @field:Size(
        max = 255
    )
    val reason: String? = null
)