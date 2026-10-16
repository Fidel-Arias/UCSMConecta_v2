package com.ucsm.conecta.ucsmconecta.participant.api

import com.ucsm.conecta.ucsmconecta.participant.api.dto.CreateParticipantRequest
import com.ucsm.conecta.ucsmconecta.participant.api.dto.ParticipantResponse
import com.ucsm.conecta.ucsmconecta.participant.api.dto.UpdateParticipantRequest
import com.ucsm.conecta.ucsmconecta.participant.application.ParticipantService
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
    "/api/v2/participants"
)
@Validated
@PreAuthorize(
    "hasAnyRole('SUPER_ADMIN', 'ADMIN', 'ORGANIZER', 'ATTENDANCE_STAFF', 'REFRESHMENT_STAFF')"
)
class ParticipantController(

    private val participantService:
    ParticipantService
) {

    @PostMapping
    @ResponseStatus(
        HttpStatus.CREATED
    )
    fun create(
        @Valid
        @RequestBody
        request: CreateParticipantRequest,

        authentication: Authentication
    ): ParticipantResponse {

        return participantService
            .create(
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
    ): PageResponse<ParticipantResponse> {

        return participantService.search(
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

    @GetMapping("/{code}")
    fun findByCode(
        @PathVariable
        code: UUID
    ): ParticipantResponse {

        return participantService
            .findByCode(code)
    }

    @GetMapping(
        "/by-document/{documentNumber}"
    )
    fun findByDocumentNumber(
        @PathVariable
        documentNumber: String
    ): ParticipantResponse {

        return participantService
            .findByDocumentNumber(
                documentNumber
            )
    }

    @PatchMapping("/{code}")
    fun update(
        @PathVariable
        code: UUID,

        @Valid
        @RequestBody
        request: UpdateParticipantRequest,

        authentication: Authentication
    ): ParticipantResponse {

        return participantService
            .update(
                code,
                request,
                authentication
            )
    }
}