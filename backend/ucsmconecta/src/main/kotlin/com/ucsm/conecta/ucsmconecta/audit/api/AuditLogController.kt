package com.ucsm.conecta.ucsmconecta.audit.api

import com.ucsm.conecta.ucsmconecta.audit.api.dto.AuditLogResponse
import com.ucsm.conecta.ucsmconecta.audit.application.AuditLogService
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v2/audit-logs")
class AuditLogController(
    private val auditLogService: AuditLogService
) {

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    fun searchAuditLogs(
        @RequestParam(required = false) search: String?,
        @RequestParam(required = false) action: String?,
        @RequestParam(required = false) entityType: String?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): ResponseEntity<PageResponse<AuditLogResponse>> {
        val result = auditLogService.searchAuditLogs(
            search = search,
            action = action,
            entityType = entityType,
            page = page,
            size = size
        )
        return ResponseEntity.ok(result)
    }
}
