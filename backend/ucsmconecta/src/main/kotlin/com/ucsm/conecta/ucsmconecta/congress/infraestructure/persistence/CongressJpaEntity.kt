package com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence

import com.ucsm.conecta.ucsmconecta.academic.professionalschool.infraestructure.persistence.ProfessionalSchoolJpaEntity
import jakarta.persistence.*
import org.hibernate.annotations.Generated
import org.hibernate.generator.EventType
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(
    name = "congress",
    schema = "ucsm"
)
class CongressJpaEntity(

    @Column(
        name = "code",
        nullable = false,
        unique = true,
        updatable = false
    )
    var code: UUID,

    @Column(
        name = "acronym",
        nullable = false,
        length = 50
    )
    var acronym: String,

    @Column(
        name = "name",
        nullable = false,
        length = 200
    )
    var name: String,

    @Column(
        name = "start_date",
        nullable = false
    )
    var startDate: LocalDate,

    @Column(
        name = "end_date",
        nullable = false
    )
    var endDate: LocalDate,

    @Column(
        name = "min_attendance_required",
        nullable = false
    )
    var minAttendanceRequired: Int,

    @Column(
        name = "max_refreshments_allowed",
        nullable = false
    )
    var maxRefreshmentsAllowed: Int,

    @Column(
        name = "daily_refreshment_limit",
        nullable = false
    )
    var dailyRefreshmentLimit: Int,

    @ManyToOne(
        fetch = FetchType.LAZY,
        optional = false
    )
    @JoinColumn(
        name = "professional_school_id",
        nullable = false
    )
    var professionalSchool:
    ProfessionalSchoolJpaEntity,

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