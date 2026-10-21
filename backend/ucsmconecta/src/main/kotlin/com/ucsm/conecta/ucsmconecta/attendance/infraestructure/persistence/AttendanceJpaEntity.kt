package com.ucsm.conecta.ucsmconecta.attendance.infraestructure.persistence

import com.ucsm.conecta.ucsmconecta.attendance.domain.AttendanceCancellationSource
import com.ucsm.conecta.ucsmconecta.attendance.domain.AttendanceStatus
import com.ucsm.conecta.ucsmconecta.presentationregistration.infraestructure.persistence.PresentationRegistrationJpaEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import org.hibernate.annotations.Generated
import org.hibernate.generator.EventType
import java.time.Instant
import java.util.UUID

@Entity
@Table(
    name = "attendance",
    schema = "ucsm"
)
class AttendanceJpaEntity(

    @Column(
        name = "code",
        nullable = false,
        unique = true,
        updatable = false
    )
    var code: UUID,

    @ManyToOne(
        fetch = FetchType.LAZY,
        optional = false
    )
    @JoinColumn(
        name = "presentation_registration_id",
        nullable = false,
        updatable = false
    )
    var presentationRegistration:
    PresentationRegistrationJpaEntity,

    @Enumerated(EnumType.STRING)
    @Column(
        name = "status",
        nullable = false,
        length = 20
    )
    var status: AttendanceStatus =
        AttendanceStatus.PRESENT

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
        name = "attended_at",
        nullable = false,
        insertable = false,
        updatable = false
    )
    lateinit var attendedAt: Instant

    @Column(
        name = "registered_by_user_id"
    )
    var registeredByUserId: Long? = null

    @Column(
        name = "cancelled_at"
    )
    var cancelledAt: Instant? = null

    @Column(
        name = "cancellation_reason",
        length = 255
    )
    var cancellationReason: String? = null

    @Enumerated(EnumType.STRING)
    @Column(
        name = "cancellation_source",
        length = 20
    )
    var cancellationSource:
            AttendanceCancellationSource? = null

    @Column(
        name = "cancelled_by_user_id"
    )
    var cancelledByUserId: Long? = null
}