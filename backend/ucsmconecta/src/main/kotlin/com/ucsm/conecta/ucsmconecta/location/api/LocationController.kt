package com.ucsm.conecta.ucsmconecta.location.api

import com.ucsm.conecta.ucsmconecta.location.api.dto.CreateLocationRequest
import com.ucsm.conecta.ucsmconecta.location.api.dto.LocationResponse
import com.ucsm.conecta.ucsmconecta.location.api.dto.UpdateLocationRequest
import com.ucsm.conecta.ucsmconecta.location.application.LocationService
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
    "/api/v2/locations"
)
@Validated
class LocationController(

    private val locationService:
    LocationService
) {

    @PreAuthorize(
        "hasRole('SUPER_ADMIN')"
    )
    @PostMapping
    @ResponseStatus(
        HttpStatus.CREATED
    )
    fun create(
        @Valid
        @RequestBody
        request: CreateLocationRequest,

        authentication: Authentication
    ): LocationResponse {

        return locationService.create(
            request,
            authentication
        )
    }

    @GetMapping
    fun search(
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
    ): PageResponse<LocationResponse> {

        return locationService.search(
            search = search,
            active = active,
            page = page,
            size = size
        )
    }

    @GetMapping("/{code}")
    fun findByCode(
        @PathVariable
        code: UUID
    ): LocationResponse {

        return locationService
            .findByCode(code)
    }

    @PreAuthorize(
        "hasRole('SUPER_ADMIN')"
    )
    @PatchMapping("/{code}")
    fun update(
        @PathVariable
        code: UUID,

        @Valid
        @RequestBody
        request: UpdateLocationRequest,

        authentication: Authentication
    ): LocationResponse {

        return locationService.update(
            code,
            request,
            authentication
        )
    }
}