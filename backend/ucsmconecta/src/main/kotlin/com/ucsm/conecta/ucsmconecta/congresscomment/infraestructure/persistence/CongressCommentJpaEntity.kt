package com.ucsm.conecta.ucsmconecta.congresscomment.infraestructure.persistence

import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaEntity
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
    name = "congress_comment",
    schema = "ucsm"
)
class CongressCommentJpaEntity(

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
        fetch = FetchType.LAZY
    )
    @JoinColumn(
        name = "parent_comment_id",
        updatable = false
    )
    var parentComment:
    CongressCommentJpaEntity? = null,

    @Column(
        name = "content",
        nullable = false,
        columnDefinition = "text"
    )
    var content: String,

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

    @Column(
        name = "edited_at"
    )
    var editedAt: Instant? = null

    @Column(
        name = "deleted_at"
    )
    var deletedAt: Instant? = null
}