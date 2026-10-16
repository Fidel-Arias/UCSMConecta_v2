package com.ucsm.conecta.ucsmconecta.academic.participanttype.api

import com.ucsm.conecta.ucsmconecta.academic.participanttype.api.dto.CreateParticipantTypeRequest
import com.ucsm.conecta.ucsmconecta.academic.participanttype.api.dto.ParticipantTypeResponse
import com.ucsm.conecta.ucsmconecta.academic.participanttype.api.dto.UpdateParticipantTypeRequest
import com.ucsm.conecta.ucsmconecta.academic.participanttype.application.ParticipantTypeService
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
    "/api/v2/participant-types"
)
@Validated
class ParticipantTypeController(

    private val participantTypeService:
    ParticipantTypeService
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
        request:
        CreateParticipantTypeRequest,

        authentication:
        Authentication
    ): ParticipantTypeResponse {

        return participantTypeService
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
    ): PageResponse<ParticipantTypeResponse> {

        return participantTypeService
            .search(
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
    ): ParticipantTypeResponse {

        return participantTypeService
            .findByCode(
                code
            )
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
        request:
        UpdateParticipantTypeRequest,

        authentication:
        Authentication
    ): ParticipantTypeResponse {

        return participantTypeService
            .update(
                code,
                request,
                authentication
            )
    }
}