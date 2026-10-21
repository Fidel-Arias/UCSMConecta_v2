package com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence

import com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence.CongressJpaEntity
import com.ucsm.conecta.ucsmconecta.participant.infraestructure.persistence.ParticipantJpaEntity
import com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus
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
    name = "participant_congress",
    schema = "ucsm"
)
class ParticipantCongressJpaEntity(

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
        name = "participant_id",
        nullable = false,
        updatable = false
    )
    var participant: ParticipantJpaEntity,

    @ManyToOne(
        fetch = FetchType.LAZY,
        optional = false
    )
    @JoinColumn(
        name = "congress_id",
        nullable = false,
        updatable = false
    )
    var congress: CongressJpaEntity,

    @Enumerated(
        EnumType.STRING
    )
    @Column(
        name = "status",
        nullable = false,
        length = 30
    )
    var status:
    ParticipantCongressStatus =
        ParticipantCongressStatus.REGISTERED,

    /*
     * Nunca se devolverá al cliente.
     *
     * Guardaremos solamente SHA-256 del token QR,
     * nunca el token original.
     */
    @Column(
        name = "qr_token_hash",
        length = 64
    )
    var qrTokenHash: String? = null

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
        name = "registered_at",
        nullable = false,
        insertable = false,
        updatable = false
    )
    lateinit var registeredAt: Instant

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