package com.ucsm.conecta.ucsmconecta.academic.professionalschool.infraestructure.persistence

import jakarta.persistence.*
import java.time.Instant
import java.util.UUID
import org.hibernate.annotations.Generated
import org.hibernate.generator.EventType

@Entity
@Table(
    name = "professional_school",
    schema = "ucsm"
)
class ProfessionalSchoolJpaEntity(

    @Column(
        name = "code",
        nullable = false,
        unique = true,
        updatable = false
    )
    var code: UUID,

    @Column(
        name = "school_key",
        nullable = false,
        unique = true,
        length = 50
    )
    var schoolKey: String,

    @Column(
        name = "name",
        nullable = false,
        length = 150
    )
    var name: String,

    @Column(
        name = "is_active",
        nullable = false
    )
    var isActive: Boolean = true

) {

    @Id
    @GeneratedValue(
        strategy = GenerationType.IDENTITY
    )
    var id: Long? = null

    @Generated(
        event = [EventType.INSERT]
    )
    @Column(
        name = "created_at",
        nullable = false,
        insertable = false,
        updatable = false
    )
    lateinit var createdAt: Instant

    @Generated(
        event = [
            EventType.INSERT,
            EventType.UPDATE
        ]
    )
    @Column(
        name = "updated_at",
        insertable = false,
        updatable = false
    )
    var updatedAt: Instant? = null

    @Column(
        name = "created_by_user_id"
    )
    var createdByUserId: Long? = null

    @Column(
        name = "updated_by_user_id"
    )
    var updatedByUserId: Long? = null
}