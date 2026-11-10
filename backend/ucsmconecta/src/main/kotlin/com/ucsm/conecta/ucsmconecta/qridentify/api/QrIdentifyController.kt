package com.ucsm.conecta.ucsmconecta.qridentify.api

import com.ucsm.conecta.ucsmconecta.qridentify.api.dto.QrIdentifyRequest
import com.ucsm.conecta.ucsmconecta.qridentify.api.dto.QrIdentifyResponse
import com.ucsm.conecta.ucsmconecta.qridentify.application.QrIdentifyService
import jakarta.validation.Valid
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v2/qr")
class QrIdentifyController(
    private val service: QrIdentifyService
) {

    /** Solo Super Administrador: dice a quién pertenece un QR, devolviendo únicamente el nombre. */
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @PostMapping("/identify")
    fun identify(@Valid @RequestBody request: QrIdentifyRequest): QrIdentifyResponse =
        service.identify(request.code)
}
