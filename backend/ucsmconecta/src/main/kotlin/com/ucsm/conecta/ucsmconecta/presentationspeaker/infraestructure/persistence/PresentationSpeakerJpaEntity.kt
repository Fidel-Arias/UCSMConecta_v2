package com.ucsm.conecta.ucsmconecta.presentationspeaker.infraestructure.persistence

import com.ucsm.conecta.ucsmconecta.presentation.infraestructure.persistence.PresentationJpaEntity
import com.ucsm.conecta.ucsmconecta.speaker.infraestructure.persistence.SpeakerJpaEntity
import jakarta.persistence.*
import org.hibernate.annotations.Generated
import org.hibernate.generator.EventType
import java.time.Instant

@Entity
@Table(
    name = "presentation_speaker",
    schema = "ucsm",
    uniqueConstraints = [
        UniqueConstraint(
            name = "uq_presentation_speaker",
            columnNames = [
                "presentation_id",
                "speaker_id"
            ]
        )
    ]
)
class PresentationSpeakerJpaEntity(

    @ManyToOne(
        fetch = FetchType.LAZY,
        optional = false
    )
    @JoinColumn(
        name = "presentation_id",
        nullable = false,
        updatable = false
    )
    var presentation:
    PresentationJpaEntity,

    @ManyToOne(
        fetch = FetchType.LAZY,
        optional = false
    )
    @JoinColumn(
        name = "speaker_id",
        nullable = false,
        updatable = false
    )
    var speaker:
    SpeakerJpaEntity

) {

    @Id
    @GeneratedValue(
        strategy = GenerationType.IDENTITY
    )
    var id: Long? = null

    @Generated(event = [EventType.INSERT])
    @Column(
        name = "created_at",
        nullable = false,
        insertable = false,
        updatable = false
    )
    lateinit var createdAt: Instant
}