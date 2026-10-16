package com.ucsm.conecta.ucsmconecta.refreshment.api

import com.ucsm.conecta.ucsmconecta.refreshment.api.dto.CancelRefreshmentRequest
import com.ucsm.conecta.ucsmconecta.refreshment.api.dto.CreateRefreshmentRequest
import com.ucsm.conecta.ucsmconecta.refreshment.api.dto.RefreshmentResponse
import com.ucsm.conecta.ucsmconecta.refreshment.application.RefreshmentService
import com.ucsm.conecta.ucsmconecta.refreshment.domain.RefreshmentStatus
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
    "/api/v2/congresses/{congressCode}/refreshments"
)
@Validated
class RefreshmentController(

    private val refreshmentService:
    RefreshmentService
) {

    @PreAuthorize(
        "@congressAuthorizationService.canManageRefreshment(#congressCode, authentication)"
    )
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun deliver(
        @PathVariable
        congressCode: UUID,

        @Valid
        @RequestBody
        request: CreateRefreshmentRequest,

        authentication: Authentication
    ): RefreshmentResponse {

        return refreshmentService.deliver(
            congressCode =
                congressCode,

            request =
                request,

            authentication =
                authentication
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManageRefreshment(#congressCode, authentication)"
    )
    @GetMapping
    fun search(
        @PathVariable
        congressCode: UUID,

        @RequestParam(required = false)
        status: RefreshmentStatus?,

        @RequestParam(defaultValue = "0")
        @Min(0)
        page: Int,

        @RequestParam(defaultValue = "20")
        @Min(1)
        @Max(100)
        size: Int
    ): PageResponse<RefreshmentResponse> {

        return refreshmentService.search(
            congressCode =
                congressCode,

            status =
                status,

            page =
                page,

            size =
                size
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManageRefreshment(#congressCode, authentication)"
    )
    @GetMapping("/{refreshmentCode}")
    fun findByCode(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        refreshmentCode: UUID
    ): RefreshmentResponse {

        return refreshmentService.findByCode(
            congressCode =
                congressCode,

            refreshmentCode =
                refreshmentCode
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManageRefreshment(#congressCode, authentication)"
    )
    @PostMapping("/{refreshmentCode}/cancel")
    fun cancel(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        refreshmentCode: UUID,

        @Valid
        @RequestBody
        request: CancelRefreshmentRequest,

        authentication: Authentication
    ): RefreshmentResponse {

        return refreshmentService.cancel(
            congressCode =
                congressCode,

            refreshmentCode =
                refreshmentCode,

            request =
                request,

            authentication =
                authentication
        )
    }
}