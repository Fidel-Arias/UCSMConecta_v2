package com.ucsm.conecta.ucsmconecta.presentationregistration.infraestructure.persistence

import com.ucsm.conecta.ucsmconecta.presentationregistration.domain.PresentationRegistrationStatus
import jakarta.persistence.LockModeType
import jakarta.persistence.QueryHint
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.jpa.repository.QueryHints
import org.springframework.data.repository.query.Param
import java.util.UUID

interface PresentationRegistrationJpaRepository :
    JpaRepository<PresentationRegistrationJpaEntity, Long> {

    @Query(
        """
        SELECT pr
        FROM PresentationRegistrationJpaEntity pr

        JOIN FETCH pr.participantCongress pc
        JOIN FETCH pc.participant p
        JOIN FETCH p.person person

        JOIN FETCH pr.presentationSession ps
        JOIN FETCH ps.presentation presentation
        JOIN FETCH ps.timeBlock tb
        JOIN FETCH tb.conferenceDay cd
        JOIN FETCH ps.location location

        JOIN FETCH pc.congress congress

        WHERE pr.code = :registrationCode
          AND pc.code = :participantCongressCode
          AND congress.code = :congressCode
        """
    )
    fun findByCodeWithDetails(
        @Param("registrationCode")
        registrationCode: UUID,

        @Param("participantCongressCode")
        participantCongressCode: UUID,

        @Param("congressCode")
        congressCode: UUID
    ): PresentationRegistrationJpaEntity?

    fun findByParticipantCongressIdAndTimeBlockIdAndStatus(
        participantCongressId: Long,
        timeBlockId: Long,
        status: PresentationRegistrationStatus
    ): PresentationRegistrationJpaEntity?

    @Query(
        """
        SELECT pr
        FROM PresentationRegistrationJpaEntity pr
        WHERE pr.participantCongress.code = :participantCongressCode
          AND pr.participantCongress.congress.code = :congressCode
          AND (
                :status IS NULL
                OR pr.status = :status
          )
        """
    )
    fun findByParticipantCongress(
        @Param("participantCongressCode")
        participantCongressCode: UUID,

        @Param("congressCode")
        congressCode: UUID,

        @Param("status")
        status: PresentationRegistrationStatus?,

        pageable: Pageable
    ): Page<PresentationRegistrationJpaEntity>

    @Query(
        """
    SELECT pr
    FROM PresentationRegistrationJpaEntity pr

    JOIN FETCH pr.participantCongress pc
    JOIN FETCH pc.participant participant
    JOIN FETCH participant.person person

    JOIN FETCH pc.congress congress

    JOIN FETCH pr.presentationSession ps
    JOIN FETCH ps.presentation presentation
    JOIN FETCH ps.location location

    JOIN FETCH pr.timeBlock tb
    JOIN FETCH tb.conferenceDay cd

    WHERE pr.code = :registrationCode
      AND congress.code = :congressCode
    """
    )
    fun findByCodeAndCongressCodeWithDetails(
        @Param("registrationCode")
        registrationCode: UUID,

        @Param("congressCode")
        congressCode: UUID
    ): PresentationRegistrationJpaEntity?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000"))
    @Query(
        """
    SELECT pr
    FROM PresentationRegistrationJpaEntity pr
    JOIN pr.participantCongress pc
    JOIN pc.congress congress
    WHERE pr.code = :registrationCode
      AND congress.code = :congressCode
    """
    )
    fun findByCodeAndCongressCodeForUpdate(
        @Param("registrationCode")
        registrationCode: UUID,

        @Param("congressCode")
        congressCode: UUID
    ): PresentationRegistrationJpaEntity?

    @Query(
        """
    SELECT pr
    FROM PresentationRegistrationJpaEntity pr

    JOIN FETCH pr.participantCongress pc
    JOIN FETCH pc.congress congress

    JOIN FETCH pr.presentationSession ps
    JOIN FETCH ps.presentation presentation
    JOIN FETCH ps.location location

    JOIN FETCH pr.timeBlock tb
    JOIN FETCH tb.conferenceDay cd

    WHERE pc.id = :participantCongressId

    ORDER BY
        cd.date DESC,
        tb.startTime DESC,
        pr.registeredAt DESC
    """
    )
    fun findAllByParticipantCongressIdWithDetails(
        @Param("participantCongressId")
        participantCongressId: Long
    ): List<PresentationRegistrationJpaEntity>

    @Query(
        """
    SELECT pr
    FROM PresentationRegistrationJpaEntity pr

    JOIN FETCH pr.participantCongress pc
    JOIN FETCH pc.congress congress

    JOIN FETCH pr.presentationSession ps
    JOIN FETCH ps.presentation presentation
    JOIN FETCH ps.location location

    JOIN FETCH pr.timeBlock tb
    JOIN FETCH tb.conferenceDay cd

    WHERE pr.code = :registrationCode
      AND pc.id = :participantCongressId
      AND congress.code = :congressCode
    """
    )
    fun findMyRegistrationWithDetails(
        @Param("registrationCode")
        registrationCode: UUID,

        @Param("participantCongressId")
        participantCongressId: Long,

        @Param("congressCode")
        congressCode: UUID
    ): PresentationRegistrationJpaEntity?

    @Query(
        """
        SELECT COUNT(pr)
        FROM PresentationRegistrationJpaEntity pr
        WHERE pr.presentationSession.id = :sessionId
          AND pr.status = :#{T(com.ucsm.conecta.ucsmconecta.presentationregistration.domain.PresentationRegistrationStatus).ACTIVE}
        """
    )
    fun countActiveByPresentationSessionId(
        @Param("sessionId")
        sessionId: Long
    ): Long

    @Query(
        """
        SELECT COUNT(pr)
        FROM PresentationRegistrationJpaEntity pr
        WHERE pr.presentationSession.code = :sessionCode
          AND pr.status = :#{T(com.ucsm.conecta.ucsmconecta.presentationregistration.domain.PresentationRegistrationStatus).ACTIVE}
        """
    )
    fun countActiveByPresentationSessionCode(
        @Param("sessionCode")
        sessionCode: UUID
    ): Long

    @Query(
        value = """
        SELECT pr
        FROM PresentationRegistrationJpaEntity pr
        JOIN FETCH pr.participantCongress pc
        JOIN FETCH pc.participant participant
        JOIN FETCH participant.person person
        JOIN FETCH participant.participantType pt
        JOIN FETCH pc.congress congress
        LEFT JOIN FETCH participant.professionalSchool ps
        JOIN FETCH pr.presentationSession session
        WHERE session.code = :sessionCode
          AND congress.code = :congressCode
          AND (:status IS NULL OR pr.status = :status)
          AND (
            :search IS NULL OR :search = ''
            OR LOWER(person.names) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(person.paternalSurname) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(person.maternalSurname) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(person.documentNumber) LIKE LOWER(CONCAT('%', :search, '%'))
          )
        ORDER BY pr.registeredAt DESC
        """,
        countQuery = """
        SELECT COUNT(pr)
        FROM PresentationRegistrationJpaEntity pr
        JOIN pr.participantCongress pc
        JOIN pc.participant participant
        JOIN participant.person person
        JOIN pr.presentationSession session
        WHERE session.code = :sessionCode
          AND pc.congress.code = :congressCode
          AND (:status IS NULL OR pr.status = :status)
          AND (
            :search IS NULL OR :search = ''
            OR LOWER(person.names) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(person.paternalSurname) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(person.maternalSurname) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(person.documentNumber) LIKE LOWER(CONCAT('%', :search, '%'))
          )
        """
    )
    fun findBySessionCodeAndCongressCode(
        @Param("sessionCode")
        sessionCode: UUID,

        @Param("congressCode")
        congressCode: UUID,

        @Param("status")
        status: PresentationRegistrationStatus?,

        @Param("search")
        search: String?,

        pageable: Pageable
    ): Page<PresentationRegistrationJpaEntity>
}