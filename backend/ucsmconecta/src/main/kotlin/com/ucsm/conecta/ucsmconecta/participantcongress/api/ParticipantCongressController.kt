package com.ucsm.conecta.ucsmconecta.participantcongress.api

import com.ucsm.conecta.ucsmconecta.participantcongress.api.dto.ParticipantCongressResponse
import com.ucsm.conecta.ucsmconecta.participantcongress.api.dto.RegisterParticipantRequest
import com.ucsm.conecta.ucsmconecta.participantcongress.api.dto.UpdateParticipantCongressStatusRequest
import com.ucsm.conecta.ucsmconecta.participantcongress.application.ParticipantCongressService
import com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus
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
    "/api/v2/congresses/{congressCode}/participants"
)
@Validated
class ParticipantCongressController(

    private val participantCongressService:
    ParticipantCongressService
) {

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @PostMapping
    @ResponseStatus(
        HttpStatus.CREATED
    )
    fun register(
        @PathVariable
        congressCode: UUID,

        @Valid
        @RequestBody
        request:
        RegisterParticipantRequest,

        authentication:
        Authentication
    ): ParticipantCongressResponse {

        return participantCongressService
            .register(
                congressCode =
                    congressCode,

                request =
                    request,

                authentication =
                    authentication
            )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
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
        status:
        ParticipantCongressStatus?,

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
    ): PageResponse<ParticipantCongressResponse> {

        return participantCongressService
            .search(
                congressCode =
                    congressCode,

                search =
                    search,

                status =
                    status,

                page =
                    page,

                size =
                    size
            )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @GetMapping(
        "/{registrationCode}"
    )
    fun findByCode(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        registrationCode: UUID
    ): ParticipantCongressResponse {

        return participantCongressService
            .findByCode(
                congressCode =
                    congressCode,

                registrationCode =
                    registrationCode
            )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @PatchMapping(
        "/{registrationCode}/status"
    )
    fun updateStatus(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        registrationCode: UUID,

        @Valid
        @RequestBody
        request:
        UpdateParticipantCongressStatusRequest,

        authentication:
        Authentication
    ): ParticipantCongressResponse {

        return participantCongressService
            .updateStatus(
                congressCode =
                    congressCode,

                registrationCode =
                    registrationCode,

                request =
                    request,

                authentication =
                    authentication
            )
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @GetMapping(
        "/{registrationCode}/qr-image",
        produces = [
            org.springframework.http.MediaType.IMAGE_PNG_VALUE,
            org.springframework.http.MediaType.ALL_VALUE
        ]
    )
    fun getQrImage(
        @PathVariable
        congressCode: UUID,

        @PathVariable
        registrationCode: UUID
    ): org.springframework.http.ResponseEntity<ByteArray> {
        val bytes = participantCongressService.getQrImageBytes(
            congressCode = congressCode,
            registrationCode = registrationCode
        )
        return org.springframework.http.ResponseEntity.ok()
            .contentType(org.springframework.http.MediaType.IMAGE_PNG)
            .body(bytes)
    }

    @PreAuthorize(
        "@congressAuthorizationService.canManage(#congressCode, authentication)"
    )
    @GetMapping("/qr-zip")
    fun downloadQrZip(
        @PathVariable
        congressCode: UUID,

        @RequestParam(required = false)
        status: ParticipantCongressStatus?
    ): org.springframework.http.ResponseEntity<ByteArray> {
        val zip = participantCongressService.exportQrZip(congressCode, status)
        return org.springframework.http.ResponseEntity.ok()
            .contentType(org.springframework.http.MediaType.parseMediaType("application/zip"))
            .header(
                org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                org.springframework.http.ContentDisposition.attachment().filename("codigos-qr.zip").build().toString()
            )
            .body(zip)
    }
}
