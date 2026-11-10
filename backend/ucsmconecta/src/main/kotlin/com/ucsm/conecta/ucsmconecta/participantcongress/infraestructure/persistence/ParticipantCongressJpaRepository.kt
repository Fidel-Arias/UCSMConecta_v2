package com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import jakarta.persistence.LockModeType
import jakarta.persistence.QueryHint
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.QueryHints
import java.util.UUID

interface ParticipantCongressJpaRepository :
    JpaRepository<ParticipantCongressJpaEntity, Long> {

    fun existsByParticipantIdAndCongressId(
        participantId: Long,
        congressId: Long
    ): Boolean

    @Query(
        """
        SELECT pc
        FROM ParticipantCongressJpaEntity pc

        JOIN FETCH pc.participant p
        JOIN FETCH p.person person
        JOIN FETCH p.participantType pt
        JOIN FETCH p.professionalSchool ps

        JOIN FETCH pc.congress c
        JOIN FETCH c.professionalSchool cps

        WHERE pc.code = :registrationCode
        AND c.code = :congressCode
        """
    )
    fun findByCodeAndCongressCodeWithDetails(
        @Param("registrationCode")
        registrationCode: UUID,

        @Param("congressCode")
        congressCode: UUID
    ): ParticipantCongressJpaEntity?

    @Query(
        value = """
            SELECT pc.*
            FROM ucsm.participant_congress pc

            INNER JOIN ucsm.participant p
                ON p.id = pc.participant_id

            INNER JOIN ucsm.person pe
                ON pe.id = p.person_id

            INNER JOIN ucsm.congress c
                ON c.id = pc.congress_id

            WHERE c.code = :congressCode

            AND (
                CAST(:status AS varchar) IS NULL
                OR pc.status = :status
            )

            ORDER BY
                pe.paternal_surname,
                pe.maternal_surname NULLS LAST,
                pe.names
        """,
        countQuery = """
            SELECT COUNT(*)
            FROM ucsm.participant_congress pc

            INNER JOIN ucsm.congress c
                ON c.id = pc.congress_id

            WHERE c.code = :congressCode

            AND (
                CAST(:status AS varchar) IS NULL
                OR pc.status = :status
            )
        """,
        nativeQuery = true
    )
    fun findAllByCongressCode(
        @Param("congressCode")
        congressCode: UUID,

        @Param("status")
        status: String?,

        pageable: Pageable
    ): Page<ParticipantCongressJpaEntity>

    @Query(
        value = """
            SELECT pc.*
            FROM ucsm.participant_congress pc

            INNER JOIN ucsm.participant p
                ON p.id = pc.participant_id

            INNER JOIN ucsm.person pe
                ON pe.id = p.person_id

            INNER JOIN ucsm.congress c
                ON c.id = pc.congress_id

            WHERE c.code = :congressCode

            AND (
                pe.document_number LIKE CONCAT('%', :search, '%')
                OR pe.names ILIKE CONCAT('%', :search, '%')
                OR pe.paternal_surname ILIKE CONCAT('%', :search, '%')
                OR pe.maternal_surname ILIKE CONCAT('%', :search, '%')
                OR pe.email ILIKE CONCAT('%', :search, '%')
            )

            AND (
                CAST(:status AS varchar) IS NULL
                OR pc.status = :status
            )

            ORDER BY
                pe.paternal_surname,
                pe.maternal_surname NULLS LAST,
                pe.names
        """,
        countQuery = """
            SELECT COUNT(*)
            FROM ucsm.participant_congress pc

            INNER JOIN ucsm.participant p
                ON p.id = pc.participant_id

            INNER JOIN ucsm.person pe
                ON pe.id = p.person_id

            INNER JOIN ucsm.congress c
                ON c.id = pc.congress_id

            WHERE c.code = :congressCode

            AND (
                pe.document_number LIKE CONCAT('%', :search, '%')
                OR pe.names ILIKE CONCAT('%', :search, '%')
                OR pe.paternal_surname ILIKE CONCAT('%', :search, '%')
                OR pe.maternal_surname ILIKE CONCAT('%', :search, '%')
                OR pe.email ILIKE CONCAT('%', :search, '%')
            )

            AND (
                CAST(:status AS varchar) IS NULL
                OR pc.status = :status
            )
        """,
        nativeQuery = true
    )
    fun searchByCongressCode(
        @Param("congressCode")
        congressCode: UUID,

        @Param("search")
        search: String,

        @Param("status")
        status: String?,

        pageable: Pageable
    ): Page<ParticipantCongressJpaEntity>

    fun existsByParticipantId(
        participantId: Long
    ): Boolean

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000"))
    @Query(
        """
    SELECT pc
    FROM ParticipantCongressJpaEntity pc
    JOIN pc.congress c
    WHERE pc.code = :participantCongressCode
      AND c.code = :congressCode
    """
    )
    fun findByCodeAndCongressCodeForUpdate(
        @Param("participantCongressCode")
        participantCongressCode: UUID,

        @Param("congressCode")
        congressCode: UUID
    ): ParticipantCongressJpaEntity?

    @Query(
        """
    SELECT pc
    FROM ParticipantCongressJpaEntity pc

    JOIN FETCH pc.participant participant
    JOIN FETCH participant.person person
    JOIN FETCH participant.participantType participantType
    JOIN FETCH participant.professionalSchool professionalSchool

    JOIN FETCH pc.congress congress

    WHERE participant.id = :participantId

    ORDER BY congress.startDate DESC
    """
    )
    fun findAllByParticipantIdWithDetails(
        @Param("participantId")
        participantId: Long
    ): List<ParticipantCongressJpaEntity>

    @Query(
        """
    SELECT pc
    FROM ParticipantCongressJpaEntity pc

    JOIN FETCH pc.participant participant
    JOIN FETCH participant.person person
    JOIN FETCH participant.participantType participantType
    JOIN FETCH participant.professionalSchool professionalSchool

    JOIN FETCH pc.congress congress

    WHERE participant.id = :participantId
      AND congress.code = :congressCode
    """
    )
    fun findByParticipantIdAndCongressCodeWithDetails(
        @Param("participantId")
        participantId: Long,

        @Param("congressCode")
        congressCode: UUID
    ): ParticipantCongressJpaEntity?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000"))
    @Query(
        """
    SELECT pc
    FROM ParticipantCongressJpaEntity pc
    JOIN pc.participant participant
    JOIN pc.congress congress
    WHERE participant.id = :participantId
      AND congress.code = :congressCode
    """
    )
    fun findByParticipantIdAndCongressCodeForUpdate(
        @Param("participantId")
        participantId: Long,

        @Param("congressCode")
        congressCode: UUID
    ): ParticipantCongressJpaEntity?

    @Query(
        """
        SELECT pc
        FROM ParticipantCongressJpaEntity pc

        JOIN FETCH pc.participant p
        JOIN FETCH p.person person

        WHERE pc.congress.code = :congressCode

        ORDER BY
            person.paternalSurname,
            person.maternalSurname,
            person.names
        """
    )
    fun findAllByCongressCodeWithPerson(
        @Param("congressCode")
        congressCode: UUID
    ): List<ParticipantCongressJpaEntity>
}
