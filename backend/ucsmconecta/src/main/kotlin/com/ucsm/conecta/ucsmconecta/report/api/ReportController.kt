package com.ucsm.conecta.ucsmconecta.report.api

import com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus
import com.ucsm.conecta.ucsmconecta.refreshment.domain.RefreshmentStatus
import com.ucsm.conecta.ucsmconecta.report.api.dto.ParticipantAttendanceReportResponse
import com.ucsm.conecta.ucsmconecta.report.api.dto.ConferenceDayReportResponse
import com.ucsm.conecta.ucsmconecta.report.api.dto.PresentationSessionReportResponse
import com.ucsm.conecta.ucsmconecta.report.api.dto.RefreshmentReportResponse
import com.ucsm.conecta.ucsmconecta.report.api.dto.VotesReportResponse
import com.ucsm.conecta.ucsmconecta.report.application.ReportService
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/v2/congresses/{congressCode}/reports")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'ORGANIZER')")
class ReportController(
    private val reportService: ReportService
) {

    private val excelMediaType = MediaType.parseMediaType(
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    )

    // 1. Reporte de Asistencia por Día
    @GetMapping("/attendance-by-day")
    fun getConferenceDayReport(
        @PathVariable congressCode: UUID,
        @RequestParam(required = false) dayCode: UUID?
    ): ConferenceDayReportResponse {
        return reportService.getConferenceDayReport(congressCode, dayCode)
    }

    @GetMapping("/attendance-by-day/export")
    fun exportConferenceDayReport(
        @PathVariable congressCode: UUID,
        @RequestParam(required = false) dayCode: UUID?
    ): ResponseEntity<ByteArray> {
        val excelBytes = reportService.exportConferenceDayReport(congressCode, dayCode)
        return ResponseEntity.ok()
            .contentType(excelMediaType)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"reporte_asistencia_por_dia.xlsx\"")
            .body(excelBytes)
    }

    // 2. Reporte de Asistencia por Sesión de Ponencia
    @GetMapping("/attendance-by-session")
    fun getPresentationSessionReport(
        @PathVariable congressCode: UUID,
        @RequestParam(required = false) sessionCode: UUID?
    ): PresentationSessionReportResponse {
        return reportService.getPresentationSessionReport(congressCode, sessionCode)
    }

    @GetMapping("/attendance-by-session/export")
    fun exportPresentationSessionReport(
        @PathVariable congressCode: UUID,
        @RequestParam(required = false) sessionCode: UUID?
    ): ResponseEntity<ByteArray> {
        val excelBytes = reportService.exportPresentationSessionReport(congressCode, sessionCode)
        return ResponseEntity.ok()
            .contentType(excelMediaType)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"reporte_asistencia_por_sesion.xlsx\"")
            .body(excelBytes)
    }

    // 3. Reporte de Refrigerios
    @GetMapping("/refreshments")
    fun getRefreshmentReport(
        @PathVariable congressCode: UUID,
        @RequestParam(required = false) status: RefreshmentStatus?
    ): RefreshmentReportResponse {
        return reportService.getRefreshmentReport(congressCode, status)
    }

    @GetMapping("/refreshments/export")
    fun exportRefreshmentReport(
        @PathVariable congressCode: UUID,
        @RequestParam(required = false) status: RefreshmentStatus?
    ): ResponseEntity<ByteArray> {
        val excelBytes = reportService.exportRefreshmentReport(congressCode, status)
        return ResponseEntity.ok()
            .contentType(excelMediaType)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"reporte_refrigerios.xlsx\"")
            .body(excelBytes)
    }

    // 4. Reporte de Votaciones por Ponencia
    @GetMapping("/votes")
    fun getVotesReport(
        @PathVariable congressCode: UUID
    ): VotesReportResponse {
        return reportService.getVotesReport(congressCode)
    }

    @GetMapping("/votes/export")
    fun exportVotesReport(
        @PathVariable congressCode: UUID
    ): ResponseEntity<ByteArray> {
        val excelBytes = reportService.exportVotesReport(congressCode)
        return ResponseEntity.ok()
            .contentType(excelMediaType)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"reporte_votaciones.xlsx\"")
            .body(excelBytes)
    }

    // 5. Asistencias por participante (estado + total de asistencias)
    @GetMapping("/attendance-by-participant")
    fun getParticipantAttendanceReport(
        @PathVariable congressCode: UUID,
        @RequestParam(required = false) status: ParticipantCongressStatus?
    ): ParticipantAttendanceReportResponse {
        return reportService.getParticipantAttendanceReport(congressCode, status)
    }

    @GetMapping("/attendance-by-participant/export")
    fun exportParticipantAttendanceReport(
        @PathVariable congressCode: UUID,
        @RequestParam(required = false) status: ParticipantCongressStatus?
    ): ResponseEntity<ByteArray> {
        val excelBytes = reportService.exportParticipantAttendanceReport(congressCode, status)
        return ResponseEntity.ok()
            .contentType(excelMediaType)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"reporte_asistencia_por_participante.xlsx\"")
            .body(excelBytes)
    }
}
