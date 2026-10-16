package com.ucsm.conecta.ucsmconecta.speaker.infraestructure.persistence

import com.ucsm.conecta.ucsmconecta.academic.academicdegree.infraestructure.persistence.AcademicDegreeJpaEntity
import jakarta.persistence.*
import org.hibernate.annotations.Generated
import org.hibernate.generator.EventType
import java.time.Instant
import java.util.UUID

@Entity
@Table(
    name = "speaker",
    schema = "ucsm"
)
class SpeakerJpaEntity(

    @Column(
        name = "code",
        nullable = false,
        unique = true,
        updatable = false
    )
    var code: UUID,

    @Column(
        name = "names",
        nullable = false,
        length = 100
    )
    var names: String,

    @Column(
        name = "paternal_surname",
        nullable = false,
        length = 100
    )
    var paternalSurname: String,

    @Column(
        name = "maternal_surname",
        length = 100
    )
    var maternalSurname: String? = null,

    @ManyToOne(
        fetch = FetchType.LAZY,
        optional = true
    )
    @JoinColumn(
        name = "academic_degree_id"
    )
    var academicDegree:
    AcademicDegreeJpaEntity? = null,

    @Column(
        name = "biography",
        columnDefinition = "text"
    )
    var biography: String? = null,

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

    @Column(
        name = "created_by_user_id"
    )
    var createdByUserId: Long? = null

    @Column(
        name = "updated_by_user_id"
    )
    var updatedByUserId: Long? = null
}