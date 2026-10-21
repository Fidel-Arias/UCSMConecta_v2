package com.ucsm.conecta.ucsmconecta.me.api

import com.ucsm.conecta.ucsmconecta.me.api.dto.MeCongressResponse
import com.ucsm.conecta.ucsmconecta.me.api.dto.MeProfileResponse
import com.ucsm.conecta.ucsmconecta.me.api.dto.MeScheduleResponse
import com.ucsm.conecta.ucsmconecta.me.application.MeService
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v2/me")
class MeController(

    private val meService:
    MeService
) {

    @GetMapping
    fun getProfile(
        authentication: Authentication
    ): MeProfileResponse {

        return meService.getProfile(
            authentication
        )
    }

    @GetMapping("/congresses")
    fun getCongresses(
        authentication: Authentication
    ): List<MeCongressResponse> {

        return meService.getCongresses(
            authentication
        )
    }

    @GetMapping(
        "/congresses/{congressCode}"
    )
    fun getCongress(
        @PathVariable
        congressCode: UUID,

        authentication: Authentication
    ): MeCongressResponse {

        return meService.getCongress(
            congressCode,
            authentication
        )
    }

    @GetMapping(
        "/congresses/{congressCode}/schedule"
    )
    fun getSchedule(
        @PathVariable
        congressCode: UUID,

        authentication: Authentication
    ): MeScheduleResponse {

        return meService.getSchedule(
            congressCode =
                congressCode,

            authentication =
                authentication
        )
    }

    @GetMapping(
        "/congresses/{congressCode}/qr",
        produces = [
            org.springframework.http.MediaType.IMAGE_PNG_VALUE,
            org.springframework.http.MediaType.ALL_VALUE
        ]
    )
    fun getQrImage(
        @PathVariable
        congressCode: UUID,

        authentication: Authentication
    ): org.springframework.http.ResponseEntity<ByteArray> {
        val bytes = meService.getQrImageBytes(
            congressCode = congressCode,
            authentication = authentication
        )
        return org.springframework.http.ResponseEntity.ok()
            .contentType(org.springframework.http.MediaType.IMAGE_PNG)
            .body(bytes)
    }
}