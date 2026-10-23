package com.ucsm.conecta.ucsmconecta.presentationregistration.api

import com.ucsm.conecta.ucsmconecta.presentationregistration.api.dto.CancelPresentationRegistrationRequest
import com.ucsm.conecta.ucsmconecta.presentationregistration.api.dto.PresentationRegistrationResponse
import com.ucsm.conecta.ucsmconecta.presentationregistration.api.dto.SessionParticipantRegistrationResponse
import com.ucsm.conecta.ucsmconecta.presentationregistration.application.PresentationRegistrationService
import com.ucsm.conecta.ucsmconecta.presentationregistration.domain.PresentationRegistrationStatus
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping(
    "/api/v2/congresses/{congressCode}/sessions/{sessionCode}/registrations"
)
@Validated
class PresentationSessionRegistrationController(

    private val registrationService:
    PresentationRegistrationService
) {

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @GetMapping
    fun searchBySession(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        sessionCode: UUID,

        @RequestParam(required = false)
        status: PresentationRegistrationStatus?,

        @RequestParam(required = false)
        search: String?,

        @RequestParam(defaultValue = "0")
        @Min(0)
        page: Int,

        @RequestParam(defaultValue = "20")
        @Min(1)
        @Max(100)
        size: Int
    ): PageResponse<SessionParticipantRegistrationResponse> {

        return registrationService.searchBySession(
            congressCode = congressCode,
            sessionCode = sessionCode,
            status = status,
            search = search,
            page = page,
            size = size
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @PostMapping("/{registrationCode}/cancel")
    fun cancelFromSession(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        sessionCode: UUID,

        @PathVariable
        registrationCode: UUID,

        @Valid
        @RequestBody
        request: CancelPresentationRegistrationRequest,

        authentication: Authentication
    ): PresentationRegistrationResponse {

        return registrationService.cancelFromSession(
            congressCode = congressCode,
            sessionCode = sessionCode,
            registrationCode = registrationCode,
            request = request,
            authentication = authentication
        )
    }
}
