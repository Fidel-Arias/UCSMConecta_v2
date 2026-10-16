package com.ucsm.conecta.ucsmconecta.presentationregistration.infraestructure.persistence

import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaEntity
import com.ucsm.conecta.ucsmconecta.presentationregistration.domain.CancellationSource
import com.ucsm.conecta.ucsmconecta.presentationregistration.domain.PresentationRegistrationStatus
import com.ucsm.conecta.ucsmconecta.presentationsession.infraestructure.persistence.PresentationSessionJpaEntity
import com.ucsm.conecta.ucsmconecta.timeblock.infraestructure.persistence.TimeBlockJpaEntity
import jakarta.persistence.*
import org.hibernate.annotations.Generated
import org.hibernate.generator.EventType
import java.time.Instant
import java.util.UUID

@Entity
@Table(
    name = "presentation_registration",
    schema = "ucsm"
)
class PresentationRegistrationJpaEntity(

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

    @ManyToOne(
        fetch = FetchType.LAZY,
        optional = false
    )
    @JoinColumn(
        name = "presentation_session_id",
        nullable = false,
        updatable = false
    )
    var presentationSession:
    PresentationSessionJpaEntity,

    /*
     * Se almacena también porque así está diseñado
     * el esquema físico y participa en la FK compuesta.
     *
     * Nunca viene directamente del cliente.
     */
    @ManyToOne(
        fetch = FetchType.LAZY,
        optional = false
    )
    @JoinColumn(
        name = "time_block_id",
        nullable = false,
        updatable = false
    )
    var timeBlock:
    TimeBlockJpaEntity,

    @Enumerated(EnumType.STRING)
    @Column(
        name = "status",
        nullable = false,
        length = 20
    )
    var status:
    PresentationRegistrationStatus =
        PresentationRegistrationStatus.ACTIVE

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
            CancellationSource? = null

    @Column(
        name = "cancelled_by_user_id"
    )
    var cancelledByUserId:
            Long? = null
}