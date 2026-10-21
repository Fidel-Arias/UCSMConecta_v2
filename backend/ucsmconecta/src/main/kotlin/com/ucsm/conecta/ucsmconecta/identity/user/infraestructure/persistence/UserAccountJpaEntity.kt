package com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence

import com.ucsm.conecta.ucsmconecta.identity.person.infraestructure.persistence.PersonJpaEntity
import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(
    name = "user_account",
    schema = "ucsm"
)
class UserAccountJpaEntity(

    @Column(
        name = "code",
        nullable = false,
        unique = true,
        updatable = false
    )
    var code: UUID,

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "person_id",
        nullable = false,
        unique = true
    )
    var person: PersonJpaEntity,

    @Column(
        name = "password_hash",
        nullable = false
    )
    var passwordHash: String,

    @Column(
        name = "is_active",
        nullable = false
    )
    var isActive: Boolean = true,

    @Column(
        name = "failed_login_attempts",
        nullable = false
    )
    var failedLoginAttempts: Int = 0,

    @Column(name = "locked_until")
    var lockedUntil: Instant? = null,

    @Column(name = "last_login_at")
    var lastLoginAt: Instant? = null

) {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null

    @Column(
        name = "created_at",
        insertable = false,
        updatable = false
    )
    lateinit var createdAt: Instant

    @Column(
        name = "updated_at",
        insertable = false,
        updatable = false
    )
    var updatedAt: Instant? = null

    @Column(name = "created_by_user_id")
    var createdByUserId: Long? = null

    @Column(name = "updated_by_user_id")
    var updatedByUserId: Long? = null
}