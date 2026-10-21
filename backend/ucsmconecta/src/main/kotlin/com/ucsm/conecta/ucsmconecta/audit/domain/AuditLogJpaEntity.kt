package com.ucsm.conecta.ucsmconecta.audit.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant

@Entity
@Table(
    name = "audit_log",
    schema = "ucsm"
)
class AuditLogJpaEntity(

    @Column(
        name = "user_id"
    )
    var userId: Long? = null,

    @Column(
        name = "action",
        nullable = false,
        length = 50
    )
    var action: String,

    @Column(
        name = "entity_type",
        nullable = false,
        length = 100
    )
    var entityType: String,

    @Column(
        name = "entity_id"
    )
    var entityId: Long? = null,

    @Column(
        name = "old_values",
        columnDefinition = "jsonb"
    )
    @JdbcTypeCode(SqlTypes.JSON)
    var oldValues: String? = null,

    @Column(
        name = "new_values",
        columnDefinition = "jsonb"
    )
    @JdbcTypeCode(SqlTypes.JSON)
    var newValues: String? = null,

    @Column(
        name = "ip_address",
        columnDefinition = "inet"
    )
    @JdbcTypeCode(SqlTypes.INET)
    var ipAddress: String? = null,

    @Column(
        name = "user_agent",
        columnDefinition = "text"
    )
    var userAgent: String? = null

) {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null

    @Column(
        name = "created_at",
        nullable = false,
        updatable = false
    )
    var createdAt: Instant = Instant.now()
}
