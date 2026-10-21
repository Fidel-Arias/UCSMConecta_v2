package com.ucsm.conecta.ucsmconecta.speaker.api

import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import com.ucsm.conecta.ucsmconecta.speaker.api.dto.CreateSpeakerRequest
import com.ucsm.conecta.ucsmconecta.speaker.api.dto.SpeakerResponse
import com.ucsm.conecta.ucsmconecta.speaker.api.dto.UpdateSpeakerRequest
import com.ucsm.conecta.ucsmconecta.speaker.application.SpeakerService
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
@RequestMapping("/api/v2/speakers")
@Validated
class SpeakerController(

    private val speakerService:
    SpeakerService
) {

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @Valid
        @RequestBody
        request: CreateSpeakerRequest,

        authentication: Authentication
    ): SpeakerResponse {

        return speakerService.create(
            request,
            authentication
        )
    }

    @GetMapping
    fun search(
        @RequestParam(required = false)
        @Size(max = 100)
        search: String?,

        @RequestParam(required = false)
        active: Boolean?,

        @RequestParam(defaultValue = "0")
        @Min(0)
        page: Int,

        @RequestParam(defaultValue = "20")
        @Min(1)
        @Max(100)
        size: Int
    ): PageResponse<SpeakerResponse> {

        return speakerService.search(
            search,
            active,
            page,
            size
        )
    }

    @GetMapping("/{code}")
    fun findByCode(
        @PathVariable
        code: UUID
    ): SpeakerResponse {

        return speakerService
            .findByCode(code)
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @PatchMapping("/{code}")
    fun update(
        @PathVariable
        code: UUID,

        @Valid
        @RequestBody
        request: UpdateSpeakerRequest,

        authentication: Authentication
    ): SpeakerResponse {

        return speakerService.update(
            code,
            request,
            authentication
        )
    }
}