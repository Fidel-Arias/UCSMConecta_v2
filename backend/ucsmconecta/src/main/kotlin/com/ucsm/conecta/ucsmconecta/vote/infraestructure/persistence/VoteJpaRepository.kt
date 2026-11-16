package com.ucsm.conecta.ucsmconecta.vote.infraestructure.persistence

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface VoteJpaRepository :
    JpaRepository<VoteJpaEntity, Long> {

    fun existsByAttendanceId(
        attendanceId: Long
    ): Boolean

    fun findByAttendanceId(
        attendanceId: Long
    ): VoteJpaEntity?

    /** De estas asistencias, las que tienen voto (una consulta para toda la página del panel). */
    @Query("SELECT v.attendance.id FROM VoteJpaEntity v WHERE v.attendance.id IN :ids")
    fun findAttendanceIdsWithVote(
        @Param("ids")
        ids: Collection<Long>
    ): List<Long>

    @Query(
        """
        SELECT v
        FROM VoteJpaEntity v

        JOIN FETCH v.attendance a
        JOIN FETCH a.presentationRegistration pr

        JOIN FETCH pr.participantCongress pc
        JOIN FETCH pc.participant participant
        JOIN FETCH participant.person person
        JOIN FETCH pc.congress congress

        JOIN FETCH pr.presentationSession ps
        JOIN FETCH ps.presentation presentation
        JOIN FETCH ps.location location

        JOIN FETCH pr.timeBlock tb
        JOIN FETCH tb.conferenceDay cd

        WHERE v.code = :voteCode
          AND congress.code = :congressCode
        """
    )
    fun findByCodeAndCongressCodeWithDetails(
        @Param("voteCode")
        voteCode: UUID,

        @Param("congressCode")
        congressCode: UUID
    ): VoteJpaEntity?

    @Query(
        """
        SELECT v
        FROM VoteJpaEntity v

        JOIN v.attendance a
        JOIN a.presentationRegistration pr
        JOIN pr.participantCongress pc

        WHERE pc.congress.code = :congressCode
        """
    )
    fun findByCongress(
        @Param("congressCode")
        congressCode: UUID,

        pageable: Pageable
    ): Page<VoteJpaEntity>

    @Query(
        """
    SELECT v
    FROM VoteJpaEntity v

    JOIN FETCH v.attendance a
    JOIN FETCH a.presentationRegistration pr

    JOIN FETCH pr.participantCongress pc
    JOIN FETCH pc.congress congress

    JOIN FETCH pr.presentationSession ps
    JOIN FETCH ps.presentation presentation

    WHERE pc.id = :participantCongressId

    ORDER BY v.createdAt DESC
    """
    )
    fun findAllByParticipantCongressIdWithDetails(
        @Param("participantCongressId")
        participantCongressId: Long
    ): List<VoteJpaEntity>

    @Query(
        """
    SELECT v
    FROM VoteJpaEntity v

    JOIN FETCH v.attendance a
    JOIN FETCH a.presentationRegistration pr

    JOIN FETCH pr.participantCongress pc
    JOIN FETCH pc.congress congress

    JOIN FETCH pr.presentationSession ps
    JOIN FETCH ps.presentation presentation

    WHERE v.code = :voteCode
      AND pc.id = :participantCongressId
      AND congress.code = :congressCode
    """
    )
    fun findMyVoteWithDetails(
        @Param("voteCode")
        voteCode: UUID,

        @Param("participantCongressId")
        participantCongressId: Long,

        @Param("congressCode")
        congressCode: UUID
    ): VoteJpaEntity?

    /** Votos del congreso agrupados por sesión y puntuación (solo de asistencias válidas). Para el reporte de votaciones. */
    @Query(
        """
        SELECT r.presentationSession.id AS sessionId, v.score AS score, COUNT(v) AS votes
        FROM VoteJpaEntity v
        JOIN v.attendance a
        JOIN a.presentationRegistration r
        JOIN r.participantCongress pc
        WHERE pc.congress.code = :congressCode
          AND a.status = :status
        GROUP BY r.presentationSession.id, v.score
        """
    )
    fun countBySessionAndScore(
        @Param("congressCode")
        congressCode: UUID,

        @Param("status")
        status: com.ucsm.conecta.ucsmconecta.attendance.domain.AttendanceStatus
    ): List<SessionScoreCount>
}

/** Fila del conteo de votos: la sesión, la puntuación y cuántos votos tuvo. */
interface SessionScoreCount {
    val sessionId: Long
    val score: Short
    val votes: Long
}
