package com.ucsm.conecta.ucsmconecta.audit.infraestructure.persistence

import com.ucsm.conecta.ucsmconecta.audit.domain.AuditLogJpaEntity
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface AuditLogJpaRepository : JpaRepository<AuditLogJpaEntity, Long> {

    @Query(
        value = """
            SELECT * FROM ucsm.audit_log a
            WHERE (:search IS NULL OR :search = '' 
                   OR LOWER(a.action) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(a.entity_type) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(CAST(a.new_values AS text)) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:action IS NULL OR :action = '' OR a.action = :action)
              AND (:entityType IS NULL OR :entityType = '' OR a.entity_type = :entityType)
            ORDER BY a.created_at DESC
        """,
        countQuery = """
            SELECT count(*) FROM ucsm.audit_log a
            WHERE (:search IS NULL OR :search = '' 
                   OR LOWER(a.action) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(a.entity_type) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(CAST(a.new_values AS text)) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:action IS NULL OR :action = '' OR a.action = :action)
              AND (:entityType IS NULL OR :entityType = '' OR a.entity_type = :entityType)
        """,
        nativeQuery = true
    )
    fun searchAuditLogs(
        @Param("search") search: String?,
        @Param("action") action: String?,
        @Param("entityType") entityType: String?,
        pageable: Pageable
    ): Page<AuditLogJpaEntity>
}
