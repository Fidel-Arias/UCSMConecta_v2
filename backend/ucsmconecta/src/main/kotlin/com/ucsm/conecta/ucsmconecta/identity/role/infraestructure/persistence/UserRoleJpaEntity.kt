package com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence

import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaEntity
import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(
    name = "user_role",
    schema = "ucsm"
)
class UserRoleJpaEntity(

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "user_id",
        nullable = false
    )
    var user: UserAccountJpaEntity,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "role_id",
        nullable = false
    )
    var role: RoleJpaEntity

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
}