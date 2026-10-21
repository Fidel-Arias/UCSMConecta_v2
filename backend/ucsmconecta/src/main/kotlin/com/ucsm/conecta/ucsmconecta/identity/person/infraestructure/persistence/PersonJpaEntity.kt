package com.ucsm.conecta.ucsmconecta.identity.person.infraestructure.persistence

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.Generated
import org.hibernate.generator.EventType
import java.time.Instant
import java.util.UUID

@Entity
@Table(
    name = "person",
    schema = "ucsm"
)
class PersonJpaEntity(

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

    @Column(
        name = "document_number",
        nullable = false,
        unique = true,
        length = 20
    )
    var documentNumber: String,

    /*
     * PostgreSQL CITEXT.
     */
    @Column(
        name = "email",
        unique = true,
        columnDefinition = "citext"
    )
    var email: String? = null,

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