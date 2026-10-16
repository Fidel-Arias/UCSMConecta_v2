package com.ucsm.conecta.ucsmconecta.audit.api.dto

import java.time.Instant

data class AuditLogResponse(
    val id: Long,
    val userId: Long?,
    val userFullName: String?,
    val userEmail: String?,
    val action: String,
    val entityType: String,
    val entityId: Long?,
    val oldValues: String?,
    val newValues: String?,
    val ipAddress: String?,
    val userAgent: String?,
    val createdAt: Instant
)
