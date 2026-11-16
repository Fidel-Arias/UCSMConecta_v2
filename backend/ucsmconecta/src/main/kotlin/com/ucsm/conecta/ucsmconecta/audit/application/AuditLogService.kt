package com.ucsm.conecta.ucsmconecta.audit.application

import com.ucsm.conecta.ucsmconecta.shared.util.ClientIp
import com.ucsm.conecta.ucsmconecta.shared.util.ClientIpResolver
import org.springframework.web.context.request.RequestContextHolder
import org.springframework.web.context.request.ServletRequestAttributes
import com.ucsm.conecta.ucsmconecta.audit.api.dto.AuditLogResponse
import com.ucsm.conecta.ucsmconecta.audit.domain.AuditLogJpaEntity
import com.ucsm.conecta.ucsmconecta.audit.infraestructure.persistence.AuditLogJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class AuditLogService(
    private val auditLogRepository: AuditLogJpaRepository,
    private val userAccountRepository: UserAccountJpaRepository
) {

    /** IP pública y navegador de la petición en curso; null en tareas en segundo plano (sin petición). */
    private fun currentClient(): ClientIp? =
        (RequestContextHolder.getRequestAttributes() as? ServletRequestAttributes)?.request?.let { ClientIpResolver.resolve(it) }

    @Transactional
    fun logEvent(
        action: String,
        entityType: String,
        entityId: Long? = null,
        oldValues: String? = null,
        newValues: String? = null,
        ipAddress: String? = null,
        userAgent: String? = null,
        userId: Long? = null
    ) {
        val auditEntity = AuditLogJpaEntity(
            userId = userId,
            action = action.take(50),
            entityType = entityType.take(100),
            entityId = entityId,
            oldValues = oldValues,
            newValues = newValues,
            ipAddress = ipAddress ?: currentClient()?.address,
            userAgent = userAgent ?: currentClient()?.userAgent
        )
        auditLogRepository.save(auditEntity)
    }

    /** Igual que [logEvent], pero devuelve el id del registro (para mostrarlo al usuario como comprobante). */
    @Transactional
    fun logEventReturningId(
        action: String,
        entityType: String,
        entityId: Long? = null,
        oldValues: String? = null,
        newValues: String? = null,
        ipAddress: String? = null,
        userAgent: String? = null,
        userId: Long? = null
    ): Long? = auditLogRepository.save(
        AuditLogJpaEntity(
            userId = userId,
            action = action.take(50),
            entityType = entityType.take(100),
            entityId = entityId,
            oldValues = oldValues,
            newValues = newValues,
            ipAddress = ipAddress ?: currentClient()?.address,
            userAgent = userAgent ?: currentClient()?.userAgent
        )
    ).id

    @Transactional
    fun logEvent(
        action: String,
        targetEntity: String,
        details: String?,
        userId: Long?
    ) {
        val jsonDetails = details?.let {
            if (it.trim().startsWith("{")) it else "{\"details\": \"${it.replace("\"", "\\\"")}\"}"
        }
        logEvent(
            action = action,
            entityType = targetEntity,
            entityId = null,
            oldValues = null,
            newValues = jsonDetails,
            ipAddress = null,
            userAgent = null,
            userId = userId
        )
    }

    @Transactional(readOnly = true)
    fun searchAuditLogs(
        search: String?,
        action: String?,
        entityType: String?,
        page: Int,
        size: Int
    ): PageResponse<AuditLogResponse> {
        val pageable = PageRequest.of(page, size)
        val result = auditLogRepository.searchAuditLogs(
            search = search?.trim(),
            action = action?.trim(),
            entityType = entityType?.trim(),
            pageable = pageable
        )

        // Cache local de usuarios para evitar N+1 queries
        val userIds = result.content.mapNotNull { it.userId }.distinct()
        val usersMap = if (userIds.isNotEmpty()) {
            userAccountRepository.findAllById(userIds).associateBy { it.id }
        } else emptyMap()

        val dtos = result.content.map { log ->
            val userAccount = log.userId?.let { usersMap[it] }
            val person = userAccount?.person
            val fullName = person?.let { listOfNotNull(it.names, it.paternalSurname, it.maternalSurname).joinToString(" ") }
            val email = person?.email

            AuditLogResponse(
                id = log.id ?: 0L,
                userId = log.userId,
                userFullName = fullName,
                userEmail = email,
                action = log.action,
                entityType = log.entityType,
                entityId = log.entityId,
                oldValues = log.oldValues,
                newValues = log.newValues,
                ipAddress = log.ipAddress,
                userAgent = log.userAgent,
                createdAt = log.createdAt
            )
        }

        return PageResponse(
            content = dtos,
            page = result.number,
            size = result.size,
            totalElements = result.totalElements,
            totalPages = result.totalPages,
            first = result.isFirst,
            last = result.isLast
        )
    }
}
