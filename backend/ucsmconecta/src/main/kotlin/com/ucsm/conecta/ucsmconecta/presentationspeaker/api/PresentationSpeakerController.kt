package com.ucsm.conecta.ucsmconecta.presentationspeaker.api

import com.ucsm.conecta.ucsmconecta.presentationspeaker.api.dto.AssignSpeakerRequest
import com.ucsm.conecta.ucsmconecta.presentationspeaker.api.dto.PresentationSpeakerResponse
import com.ucsm.conecta.ucsmconecta.presentationspeaker.application.PresentationSpeakerService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping(
    "/api/v2/congresses/{congressCode}/presentations/{presentationCode}/speakers"
)
class PresentationSpeakerController(

    private val service:
    PresentationSpeakerService
) {

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun assign(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        presentationCode: UUID,

        @Valid
        @RequestBody
        request: AssignSpeakerRequest
    ): PresentationSpeakerResponse {

        return service.assign(
            congressCode,
            presentationCode,
            request
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canReadCongress(#congressCode, authentication)"
    )
    @GetMapping
    fun findAll(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        presentationCode: UUID
    ): List<PresentationSpeakerResponse> {

        return service.findAll(
            congressCode,
            presentationCode
        )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @DeleteMapping("/{speakerCode}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun remove(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        presentationCode: UUID,

        @PathVariable
        speakerCode: UUID
    ) {

        service.remove(
            congressCode,
            presentationCode,
            speakerCode
        )
    }
}