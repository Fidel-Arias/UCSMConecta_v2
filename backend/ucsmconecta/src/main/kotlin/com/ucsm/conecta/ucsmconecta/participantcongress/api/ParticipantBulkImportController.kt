package com.ucsm.conecta.ucsmconecta.participantcongress.api

import com.ucsm.conecta.ucsmconecta.participantcongress.api.dto.ImportJobResponse
import com.ucsm.conecta.ucsmconecta.participantcongress.application.ParticipantBulkImportService
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile

@RestController
@RequestMapping("/api/v2/congresses")
class ParticipantBulkImportController(
    private val participantBulkImportService: ParticipantBulkImportService
) {

    @PostMapping(
        value = ["/{congressCode}/participants/import"],
        consumes = [MediaType.MULTIPART_FORM_DATA_VALUE],
        produces = [MediaType.APPLICATION_JSON_VALUE]
    )
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'ORGANIZER') or @congressAuthorizationService.canManage(#congressCode, authentication)")
    fun importParticipantsFromExcel(
        @PathVariable("congressCode") congressCode: String,
        @RequestParam("file") file: MultipartFile,
        authentication: Authentication?
    ): ResponseEntity<ImportJobResponse> {
        val jobResponse = participantBulkImportService.initiateBulkImport(congressCode, file)
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(jobResponse)
    }

    @GetMapping(
        value = ["/{congressCode}/participants/import-jobs/{jobId}"],
        produces = [MediaType.APPLICATION_JSON_VALUE]
    )
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'ORGANIZER') or @congressAuthorizationService.canManage(#congressCode, authentication)")
    fun getImportJobStatus(
        @PathVariable("congressCode") congressCode: String,
        @PathVariable("jobId") jobId: String
    ): ResponseEntity<ImportJobResponse> {
        val jobStatus = participantBulkImportService.getImportJobStatus(jobId)
            ?: throw ResourceNotFoundException("404", "Trabajo de importación no encontrado con ID: $jobId")
        return ResponseEntity.ok(jobStatus)
    }
}
