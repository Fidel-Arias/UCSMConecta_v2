package com.ucsm.conecta.ucsmconecta.presentationsession.api

import com.ucsm.conecta.ucsmconecta.presentationsession.api.dto.CreatePresentationSessionRequest
import com.ucsm.conecta.ucsmconecta.presentationsession.api.dto.PresentationSessionResponse
import com.ucsm.conecta.ucsmconecta.presentationsession.api.dto.UpdatePresentationSessionRequest
import com.ucsm.conecta.ucsmconecta.presentationsession.application.PresentationSessionService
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
    "/api/v2/congresses/{congressCode}/sessions"
)
@Validated
class PresentationSessionController(

    private val presentationSessionService:
    PresentationSessionService
) {

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @PathVariable
        congressCode: UUID,

        @Valid
        @RequestBody
        request: CreatePresentationSessionRequest,

        authentication: Authentication
    ): PresentationSessionResponse {

        return presentationSessionService.create(
            congressCode =
                congressCode,

            request =
                request,

            authentication =
                authentication
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canReadCongress(#congressCode, authentication)"
    )
    @GetMapping
    fun search(
        @PathVariable
        congressCode: UUID,

        @RequestParam(required = false)
        dayCode: UUID?,

        @RequestParam(required = false)
        timeBlockCode: UUID?,

        @RequestParam(required = false)
        active: Boolean?,

        @RequestParam(defaultValue = "0")
        @Min(0)
        page: Int,

        @RequestParam(defaultValue = "20")
        @Min(1)
        @Max(100)
        size: Int
    ): PageResponse<PresentationSessionResponse> {

        return presentationSessionService.search(
            congressCode =
                congressCode,

            dayCode =
                dayCode,

            timeBlockCode =
                timeBlockCode,

            active =
                active,

            page =
                page,

            size =
                size
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canReadCongress(#congressCode, authentication)"
    )
    @GetMapping("/{sessionCode}")
    fun findByCode(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        sessionCode: UUID
    ): PresentationSessionResponse {

        return presentationSessionService
            .findByCode(
                congressCode =
                    congressCode,

                sessionCode =
                    sessionCode
            )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @PatchMapping("/{sessionCode}")
    fun update(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        sessionCode: UUID,

        @Valid
        @RequestBody
        request:
        UpdatePresentationSessionRequest,

        authentication: Authentication
    ): PresentationSessionResponse {

        return presentationSessionService.update(
            congressCode =
                congressCode,

            sessionCode =
                sessionCode,

            request =
                request,

            authentication =
                authentication
        )
    }
}