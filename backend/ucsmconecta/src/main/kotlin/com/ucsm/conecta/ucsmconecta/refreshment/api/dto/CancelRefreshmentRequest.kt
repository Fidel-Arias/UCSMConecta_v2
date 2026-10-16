package com.ucsm.conecta.ucsmconecta.refreshment.api.dto

import jakarta.validation.constraints.Size

data class CancelRefreshmentRequest(

    @field:Size(max = 255)
    val reason: String? = null
)