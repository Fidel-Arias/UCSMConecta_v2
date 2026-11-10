package com.ucsm.conecta.ucsmconecta.qridentify.api

import com.ucsm.conecta.ucsmconecta.qridentify.api.dto.QrIdentifyRequest
import com.ucsm.conecta.ucsmconecta.qridentify.api.dto.QrIdentifyResponse
import com.ucsm.conecta.ucsmconecta.qridentify.application.QrIdentifyService
import jakarta.validation.Valid
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v2/qr")
class QrIdentifyController(
    private val service: QrIdentifyService
) {

    /**
     * Dice a quién pertenece un QR, devolviendo únicamente el nombre. El permiso se comprueba sobre el congreso
     * del QR (Super Administrador y administradores u organizadores de ese congreso); cualquier otro recibe 404.
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/identify")
    fun identify(
        @Valid @RequestBody request: QrIdentifyRequest,
        authentication: Authentication
    ): QrIdentifyResponse =
        service.identify(request.code, authentication)
}
