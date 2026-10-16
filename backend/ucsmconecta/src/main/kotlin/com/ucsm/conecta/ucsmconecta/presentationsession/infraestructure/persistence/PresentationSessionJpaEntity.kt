package com.ucsm.conecta.ucsmconecta.presentationsession.infraestructure.persistence

import com.ucsm.conecta.ucsmconecta.location.infraestructure.persistence.LocationJpaEntity
import com.ucsm.conecta.ucsmconecta.presentation.infraestructure.persistence.PresentationJpaEntity
import com.ucsm.conecta.ucsmconecta.timeblock.infraestructure.persistence.TimeBlockJpaEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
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
    name = "presentation_session",
    schema = "ucsm"
)
class PresentationSessionJpaEntity(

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
        name = "presentation_id",
        nullable = false
    )
    var presentation:
    PresentationJpaEntity,

    @ManyToOne(
        fetch = FetchType.LAZY,
        optional = false
    )
    @JoinColumn(
        name = "time_block_id",
        nullable = false
    )
    var timeBlock:
    TimeBlockJpaEntity,

    @ManyToOne(
        fetch = FetchType.LAZY,
        optional = false
    )
    @JoinColumn(
        name = "location_id",
        nullable = false
    )
    var location:
    LocationJpaEntity,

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