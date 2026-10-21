package com.ucsm.conecta.ucsmconecta.refreshment.infraestructure.persistence

import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaEntity
import com.ucsm.conecta.ucsmconecta.refreshment.domain.RefreshmentStatus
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
    name = "refreshment",
    schema = "ucsm"
)
class RefreshmentJpaEntity(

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
        name = "participant_congress_id",
        nullable = false,
        updatable = false
    )
    var participantCongress:
    ParticipantCongressJpaEntity,

    @Enumerated(EnumType.STRING)
    @Column(
        name = "status",
        nullable = false,
        length = 20
    )
    var status: RefreshmentStatus =
        RefreshmentStatus.DELIVERED

) {

    @Id
    @GeneratedValue(
        strategy = GenerationType.IDENTITY
    )
    var id: Long? = null

    @Column(
        name = "delivered_by_user_id"
    )
    var deliveredByUserId: Long? = null

    @Generated(
        event = [EventType.INSERT]
    )
    @Column(
        name = "delivered_at",
        nullable = false,
        insertable = false,
        updatable = false
    )
    lateinit var deliveredAt: Instant

    @Column(
        name = "cancelled_at"
    )
    var cancelledAt: Instant? = null

    @Column(
        name = "cancelled_by_user_id"
    )
    var cancelledByUserId: Long? = null

    @Column(
        name = "cancellation_reason",
        length = 255
    )
    var cancellationReason: String? = null
}