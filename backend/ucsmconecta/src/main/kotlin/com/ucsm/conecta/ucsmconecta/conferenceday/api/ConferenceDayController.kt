package com.ucsm.conecta.ucsmconecta.conferenceday.api

import com.ucsm.conecta.ucsmconecta.conferenceday.api.dto.ConferenceDayResponse
import com.ucsm.conecta.ucsmconecta.conferenceday.api.dto.CreateConferenceDayRequest
import com.ucsm.conecta.ucsmconecta.conferenceday.api.dto.UpdateConferenceDayRequest
import com.ucsm.conecta.ucsmconecta.conferenceday.application.ConferenceDayService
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
    "/api/v2/congresses/{congressCode}/days"
)
@Validated
class ConferenceDayController(

    private val conferenceDayService:
    ConferenceDayService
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
        request: CreateConferenceDayRequest,

        authentication: Authentication
    ): ConferenceDayResponse {

        return conferenceDayService.create(
            congressCode,
            request,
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
        active: Boolean?,

        @RequestParam(defaultValue = "0")
        @Min(0)
        page: Int,

        @RequestParam(defaultValue = "20")
        @Min(1)
        @Max(100)
        size: Int
    ): PageResponse<ConferenceDayResponse> {

        return conferenceDayService.search(
            congressCode,
            active,
            page,
            size
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canReadCongress(#congressCode, authentication)"
    )
    @GetMapping("/{dayCode}")
    fun findByCode(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        dayCode: UUID
    ): ConferenceDayResponse {

        return conferenceDayService
            .findByCode(
                congressCode,
                dayCode
            )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @PatchMapping("/{dayCode}")
    fun update(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        dayCode: UUID,

        @Valid
        @RequestBody
        request: UpdateConferenceDayRequest,

        authentication: Authentication
    ): ConferenceDayResponse {

        return conferenceDayService.update(
            congressCode,
            dayCode,
            request,
            authentication
        )
    }
}