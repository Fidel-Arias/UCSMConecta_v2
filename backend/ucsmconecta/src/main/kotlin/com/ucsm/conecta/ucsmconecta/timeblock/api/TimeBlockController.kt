package com.ucsm.conecta.ucsmconecta.timeblock.api

import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import com.ucsm.conecta.ucsmconecta.timeblock.api.dto.CreateTimeBlockRequest
import com.ucsm.conecta.ucsmconecta.timeblock.api.dto.TimeBlockResponse
import com.ucsm.conecta.ucsmconecta.timeblock.api.dto.UpdateTimeBlockRequest
import com.ucsm.conecta.ucsmconecta.timeblock.application.TimeBlockService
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
    "/api/v2/congresses/{congressCode}/days/{dayCode}/time-blocks"
)
@Validated
class TimeBlockController(

    private val timeBlockService:
    TimeBlockService
) {

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        dayCode: UUID,

        @Valid
        @RequestBody
        request: CreateTimeBlockRequest,

        authentication: Authentication
    ): TimeBlockResponse {

        return timeBlockService.create(
            congressCode =
                congressCode,

            dayCode =
                dayCode,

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

        @PathVariable
        dayCode: UUID,

        @RequestParam(required = false)
        active: Boolean?,

        @RequestParam(defaultValue = "0")
        @Min(0)
        page: Int,

        @RequestParam(defaultValue = "20")
        @Min(1)
        @Max(100)
        size: Int
    ): PageResponse<TimeBlockResponse> {

        return timeBlockService.search(
            congressCode =
                congressCode,

            dayCode =
                dayCode,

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
    @GetMapping("/{timeBlockCode}")
    fun findByCode(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        dayCode: UUID,

        @PathVariable
        timeBlockCode: UUID
    ): TimeBlockResponse {

        return timeBlockService.findByCode(
            congressCode =
                congressCode,

            dayCode =
                dayCode,

            timeBlockCode =
                timeBlockCode
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @PatchMapping("/{timeBlockCode}")
    fun update(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        dayCode: UUID,

        @PathVariable
        timeBlockCode: UUID,

        @Valid
        @RequestBody
        request: UpdateTimeBlockRequest,

        authentication: Authentication
    ): TimeBlockResponse {

        return timeBlockService.update(
            congressCode =
                congressCode,

            dayCode =
                dayCode,

            timeBlockCode =
                timeBlockCode,

            request =
                request,

            authentication =
                authentication
        )
    }
}