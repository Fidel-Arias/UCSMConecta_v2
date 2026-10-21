package com.ucsm.conecta.ucsmconecta.conferenceday.infraestructure.persistence

import com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence.CongressJpaEntity
import jakarta.persistence.*
import org.hibernate.annotations.Generated
import org.hibernate.generator.EventType
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(
    name = "conference_day",
    schema = "ucsm"
)
class ConferenceDayJpaEntity(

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
        name = "congress_id",
        nullable = false,
        updatable = false
    )
    var congress: CongressJpaEntity,

    @Column(
        name = "date",
        nullable = false
    )
    var date: LocalDate,

    @Column(
        name = "is_active",
        nullable = false
    )
    var isActive: Boolean = true

) {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null

    @Generated(event = [EventType.INSERT])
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

    @Column(name = "created_by_user_id")
    var createdByUserId: Long? = null

    @Column(name = "updated_by_user_id")
    var updatedByUserId: Long? = null
}