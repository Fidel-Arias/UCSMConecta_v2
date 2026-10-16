package com.ucsm.conecta.ucsmconecta.me.api.dto

import jakarta.validation.constraints.Size

data class CancelMyRegistrationRequest(

    @field:Size(max = 255)
    val reason: String? = null
)