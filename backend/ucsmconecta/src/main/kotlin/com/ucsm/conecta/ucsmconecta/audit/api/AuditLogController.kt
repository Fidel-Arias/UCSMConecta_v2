package com.ucsm.conecta.ucsmconecta.audit.api

import com.ucsm.conecta.ucsmconecta.audit.api.dto.AuditLogResponse
import com.ucsm.conecta.ucsmconecta.audit.application.AuditLogService
import jakarta.servlet.http.HttpServletRequest
import com.ucsm.conecta.ucsmconecta.shared.util.ClientIpResolver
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

    /**
     * Diagnóstico: muestra qué IP ve el servidor para ESTA petición y de dónde la saca. Sirve para comprobar que Nginx
     * envía la IP real (X-Forwarded-For) antes de confiar en la IP de la auditoría. No escribe nada.
     */
    @GetMapping("/my-ip")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    fun myIp(request: HttpServletRequest): Map<String, Any?> {
        val client = ClientIpResolver.resolve(request)
        return mapOf(
            "address" to client.address,
            "source" to client.source,
            "isPublic" to client.isPublic,
            // Valores tal como llegaron al servidor (antes de que Spring reescriba la dirección remota)
            "headers" to mapOf(
                "x-forwarded-for" to request.getAttribute(ClientIpResolver.ATTR_FORWARDED_FOR),
                "x-real-ip" to request.getAttribute(ClientIpResolver.ATTR_REAL_IP),
                "remote-addr" to request.getAttribute(ClientIpResolver.ATTR_PEER)
            )
        )
    }
}
