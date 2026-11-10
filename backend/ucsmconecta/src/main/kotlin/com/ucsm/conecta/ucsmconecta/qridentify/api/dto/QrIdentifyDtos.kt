package com.ucsm.conecta.ucsmconecta.qridentify.api.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class QrIdentifyRequest(
    /** Lo que contiene el QR escaneado. */
    @field:NotBlank
    @field:Size(max = 200)
    val code: String
)

/** Solo el nombre: ni documento, ni correo ni nada más. */
data class QrIdentifyResponse(
    val fullName: String
)
