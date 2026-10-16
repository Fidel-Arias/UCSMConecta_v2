package com.ucsm.conecta.ucsmconecta.presentationregistration.api

import com.ucsm.conecta.ucsmconecta.presentationregistration.api.dto.CancelPresentationRegistrationRequest
import com.ucsm.conecta.ucsmconecta.presentationregistration.api.dto.CreatePresentationRegistrationRequest
import com.ucsm.conecta.ucsmconecta.presentationregistration.api.dto.PresentationRegistrationResponse
import com.ucsm.conecta.ucsmconecta.presentationregistration.api.dto.SwitchPresentationRegistrationRequest
import com.ucsm.conecta.ucsmconecta.presentationregistration.application.PresentationRegistrationService
import com.ucsm.conecta.ucsmconecta.presentationregistration.domain.PresentationRegistrationStatus
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping(
    "/api/v2/congresses/{congressCode}/participants/{participantCongressCode}/registrations"
)
@Validated
class PresentationRegistrationController(

    private val service:
    PresentationRegistrationService
) {

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun register(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        participantCongressCode: UUID,

        @Valid
        @RequestBody
        request:
        CreatePresentationRegistrationRequest,

        authentication: Authentication
    ): PresentationRegistrationResponse {

        return service.register(
            congressCode =
                congressCode,

            participantCongressCode =
                participantCongressCode,

            request =
                request,

            authentication =
                authentication
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @GetMapping
    fun search(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        participantCongressCode: UUID,

        @RequestParam(required = false)
        status:
        PresentationRegistrationStatus?,

        @RequestParam(defaultValue = "0")
        @Min(0)
        page: Int,

        @RequestParam(defaultValue = "20")
        @Min(1)
        @Max(100)
        size: Int
    ): PageResponse<PresentationRegistrationResponse> {

        return service.search(
            congressCode =
                congressCode,

            participantCongressCode =
                participantCongressCode,

            status =
                status,

            page =
                page,

            size =
                size
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @GetMapping("/{registrationCode}")
    fun findByCode(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        participantCongressCode: UUID,

        @PathVariable
        registrationCode: UUID
    ): PresentationRegistrationResponse {

        return service.findByCode(
            congressCode,
            participantCongressCode,
            registrationCode
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @PostMapping("/{registrationCode}/cancel")
    fun cancel(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        participantCongressCode: UUID,

        @PathVariable
        registrationCode: UUID,

        @Valid
        @RequestBody
        request:
        CancelPresentationRegistrationRequest,

        authentication: Authentication
    ): PresentationRegistrationResponse {

        return service.cancel(
            congressCode =
                congressCode,

            participantCongressCode =
                participantCongressCode,

            registrationCode =
                registrationCode,

            request =
                request,

            authentication =
                authentication
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @PostMapping("/{registrationCode}/switch")
    fun switchPresentation(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        participantCongressCode: UUID,

        @PathVariable
        registrationCode: UUID,

        @Valid
        @RequestBody
        request:
        SwitchPresentationRegistrationRequest,

        authentication: Authentication
    ): PresentationRegistrationResponse {

        return service.switchPresentation(
            congressCode =
                congressCode,

            participantCongressCode =
                participantCongressCode,

            registrationCode =
                registrationCode,

            request =
                request,

            authentication =
                authentication
        )
    }
}