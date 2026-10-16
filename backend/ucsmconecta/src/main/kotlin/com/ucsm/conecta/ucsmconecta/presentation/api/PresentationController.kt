package com.ucsm.conecta.ucsmconecta.presentation.api

import com.ucsm.conecta.ucsmconecta.presentation.api.dto.CreatePresentationRequest
import com.ucsm.conecta.ucsmconecta.presentation.api.dto.PresentationResponse
import com.ucsm.conecta.ucsmconecta.presentation.api.dto.UpdatePresentationRequest
import com.ucsm.conecta.ucsmconecta.presentation.application.PresentationService
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.Size
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping(
    "/api/v2/congresses/{congressCode}/presentations"
)
@Validated
class PresentationController(

    private val presentationService:
    PresentationService
) {

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @PostMapping
    @ResponseStatus(
        HttpStatus.CREATED
    )
    fun create(
        @PathVariable
        congressCode: UUID,

        @Valid
        @RequestBody
        request: CreatePresentationRequest,

        authentication: Authentication
    ): PresentationResponse {

        return presentationService.create(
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

        @RequestParam(
            required = false
        )
        @Size(max = 100)
        search: String?,

        @RequestParam(
            required = false
        )
        active: Boolean?,

        @RequestParam(
            defaultValue = "0"
        )
        @Min(0)
        page: Int,

        @RequestParam(
            defaultValue = "20"
        )
        @Min(1)
        @Max(100)
        size: Int
    ): PageResponse<PresentationResponse> {

        return presentationService.search(
            congressCode =
                congressCode,

            search =
                search,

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
    @GetMapping("/{presentationCode}")
    fun findByCode(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        presentationCode: UUID
    ): PresentationResponse {

        return presentationService.findByCode(
            congressCode =
                congressCode,

            presentationCode =
                presentationCode
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @PatchMapping("/{presentationCode}")
    fun update(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        presentationCode: UUID,

        @Valid
        @RequestBody
        request: UpdatePresentationRequest,

        authentication: Authentication
    ): PresentationResponse {

        return presentationService.update(
            congressCode =
                congressCode,

            presentationCode =
                presentationCode,

            request =
                request,

            authentication =
                authentication
        )
    }
}