package com.ucsm.conecta.ucsmconecta.me.api

import com.ucsm.conecta.ucsmconecta.me.api.dto.CancelMyRegistrationRequest
import com.ucsm.conecta.ucsmconecta.me.api.dto.CreateMyRegistrationRequest
import com.ucsm.conecta.ucsmconecta.me.api.dto.MyRegistrationResponse
import com.ucsm.conecta.ucsmconecta.me.api.dto.SwitchMyRegistrationRequest
import com.ucsm.conecta.ucsmconecta.me.application.MeRegistrationService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping(
    "/api/v2/me/congresses/{congressCode}/registrations"
)
class MeRegistrationController(

    private val service:
    MeRegistrationService
) {

    @GetMapping
    fun findAll(
        @PathVariable
        congressCode: UUID,

        authentication: Authentication
    ): List<MyRegistrationResponse> {

        return service.findAll(
            congressCode,
            authentication
        )
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @PathVariable
        congressCode: UUID,

        @Valid
        @RequestBody
        request: CreateMyRegistrationRequest,

        authentication: Authentication
    ): MyRegistrationResponse {

        return service.create(
            congressCode,
            request,
            authentication
        )
    }

    @PostMapping("/{registrationCode}/switch")
    fun switch(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        registrationCode: UUID,

        @Valid
        @RequestBody
        request: SwitchMyRegistrationRequest,

        authentication: Authentication
    ): MyRegistrationResponse {

        return service.switch(
            congressCode,
            registrationCode,
            request,
            authentication
        )
    }

    @PostMapping("/{registrationCode}/cancel")
    fun cancel(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        registrationCode: UUID,

        @Valid
        @RequestBody
        request: CancelMyRegistrationRequest,

        authentication: Authentication
    ): MyRegistrationResponse {

        return service.cancel(
            congressCode,
            registrationCode,
            request,
            authentication
        )
    }
}