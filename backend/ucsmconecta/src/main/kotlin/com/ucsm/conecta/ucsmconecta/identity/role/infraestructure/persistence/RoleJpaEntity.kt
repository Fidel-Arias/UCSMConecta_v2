package com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence

import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(
    name = "role",
    schema = "ucsm"
)
class RoleJpaEntity(

    @Column(
        name = "code",
        nullable = false,
        unique = true,
        updatable = false
    )
    var code: UUID,

    @Column(
        name = "role_key",
        nullable = false,
        unique = true,
        length = 50
    )
    var roleKey: String,

    @Column(
        name = "name",
        nullable = false,
        length = 100
    )
    var name: String,

    @Column(
        name = "scope",
        nullable = false,
        length = 20
    )
    var scope: String,

    @Column(name = "description")
    var description: String? = null,

    @Column(
        name = "is_active",
        nullable = false
    )
    var isActive: Boolean = true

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
}