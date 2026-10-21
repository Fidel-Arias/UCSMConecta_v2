package com.ucsm.conecta.ucsmconecta.participant.infraestructure.persistence

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface ParticipantJpaRepository :
    JpaRepository<ParticipantJpaEntity, Long> {

    fun existsByPersonId(
        personId: Long
    ): Boolean

    fun findByPersonId(
        personId: Long
    ): ParticipantJpaEntity?

    @Query(
        """
        SELECT p
        FROM ParticipantJpaEntity p
        JOIN FETCH p.person person
        JOIN FETCH p.participantType pt
        JOIN FETCH p.professionalSchool ps
        WHERE p.code = :code
        """
    )
    fun findByCodeWithDetails(
        @Param("code")
        code: UUID
    ): ParticipantJpaEntity?

    @Query(
        """
        SELECT p
        FROM ParticipantJpaEntity p
        JOIN FETCH p.person person
        JOIN FETCH p.participantType pt
        JOIN FETCH p.professionalSchool ps
        WHERE person.documentNumber = :documentNumber
        """
    )
    fun findByDocumentNumberWithDetails(
        @Param("documentNumber")
        documentNumber: String
    ): ParticipantJpaEntity?

    /*
     * Cuando hay texto de búsqueda.
     *
     * Utilizamos SQL nativo para poder aprovechar los
     * índices trigram de ucsm.person.
     */
    @Query(
        value = """
            SELECT p.*
            FROM ucsm.participant p
            INNER JOIN ucsm.person pe
                ON pe.id = p.person_id
            WHERE (
                pe.document_number LIKE CONCAT('%', :search, '%')
                OR pe.names ILIKE CONCAT('%', :search, '%')
                OR pe.paternal_surname ILIKE CONCAT('%', :search, '%')
                OR pe.maternal_surname ILIKE CONCAT('%', :search, '%')
                OR pe.email ILIKE CONCAT('%', :search, '%')
            )
            AND (
                CAST(:active AS boolean) IS NULL
                OR p.is_active = :active
            )
            ORDER BY
                pe.paternal_surname,
                pe.maternal_surname NULLS LAST,
                pe.names
        """,
        countQuery = """
            SELECT COUNT(*)
            FROM ucsm.participant p
            INNER JOIN ucsm.person pe
                ON pe.id = p.person_id
            WHERE (
                pe.document_number LIKE CONCAT('%', :search, '%')
                OR pe.names ILIKE CONCAT('%', :search, '%')
                OR pe.paternal_surname ILIKE CONCAT('%', :search, '%')
                OR pe.maternal_surname ILIKE CONCAT('%', :search, '%')
                OR pe.email ILIKE CONCAT('%', :search, '%')
            )
            AND (
                CAST(:active AS boolean) IS NULL
                OR p.is_active = :active
            )
        """,
        nativeQuery = true
    )
    fun searchWithText(
        @Param("search")
        search: String,

        @Param("active")
        active: Boolean?,

        pageable: Pageable
    ): Page<ParticipantJpaEntity>

    /*
     * Sin texto.
     */
    @Query(
        value = """
            SELECT p.*
            FROM ucsm.participant p
            INNER JOIN ucsm.person pe
                ON pe.id = p.person_id
            WHERE (
                CAST(:active AS boolean) IS NULL
                OR p.is_active = :active
            )
            ORDER BY
                pe.paternal_surname,
                pe.maternal_surname NULLS LAST,
                pe.names
        """,
        countQuery = """
            SELECT COUNT(*)
            FROM ucsm.participant p
            WHERE (
                CAST(:active AS boolean) IS NULL
                OR p.is_active = :active
            )
        """,
        nativeQuery = true
    )
    fun searchWithoutText(
        @Param("active")
        active: Boolean?,

        pageable: Pageable
    ): Page<ParticipantJpaEntity>

    @Query(
        """
    SELECT p
    FROM ParticipantJpaEntity p

    JOIN FETCH p.person person
    JOIN FETCH p.participantType pt
    JOIN FETCH p.professionalSchool ps

    WHERE person.id = :personId
    """
    )
    fun findByPersonIdWithDetails(
        @Param("personId")
        personId: Long
    ): ParticipantJpaEntity?
}