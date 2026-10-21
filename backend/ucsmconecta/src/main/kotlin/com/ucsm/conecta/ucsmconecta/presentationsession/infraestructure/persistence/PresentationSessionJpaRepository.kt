package com.ucsm.conecta.ucsmconecta.presentationsession.infraestructure.persistence

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface PresentationSessionJpaRepository :
    JpaRepository<PresentationSessionJpaEntity, Long> {

    fun existsByPresentationIdAndTimeBlockId(
        presentationId: Long,
        timeBlockId: Long
    ): Boolean

    fun existsByTimeBlockIdAndLocationId(
        timeBlockId: Long,
        locationId: Long
    ): Boolean

    @Query(
        """
        SELECT CASE WHEN COUNT(ps) > 0 THEN true ELSE false END
        FROM PresentationSessionJpaEntity ps
        WHERE ps.presentation.id = :presentationId
          AND ps.timeBlock.id = :timeBlockId
          AND ps.id <> :sessionId
        """
    )
    fun existsPresentationBlockExcludingSession(
        @Param("presentationId")
        presentationId: Long,

        @Param("timeBlockId")
        timeBlockId: Long,

        @Param("sessionId")
        sessionId: Long
    ): Boolean

    @Query(
        """
        SELECT CASE WHEN COUNT(ps) > 0 THEN true ELSE false END
        FROM PresentationSessionJpaEntity ps
        WHERE ps.timeBlock.id = :timeBlockId
          AND ps.location.id = :locationId
          AND ps.id <> :sessionId
        """
    )
    fun existsLocationBlockExcludingSession(
        @Param("timeBlockId")
        timeBlockId: Long,

        @Param("locationId")
        locationId: Long,

        @Param("sessionId")
        sessionId: Long
    ): Boolean

    @Query(
        """
        SELECT ps
        FROM PresentationSessionJpaEntity ps

        JOIN FETCH ps.presentation p
        JOIN FETCH p.congress pc

        JOIN FETCH ps.timeBlock tb
        JOIN FETCH tb.conferenceDay cd
        JOIN FETCH cd.congress tbc

        JOIN FETCH ps.location l

        WHERE ps.code = :sessionCode
          AND pc.code = :congressCode
        """
    )
    fun findByCodeAndCongressCodeWithDetails(
        @Param("sessionCode")
        sessionCode: UUID,

        @Param("congressCode")
        congressCode: UUID
    ): PresentationSessionJpaEntity?

    @Query(
        value = """
        SELECT ps
        FROM PresentationSessionJpaEntity ps

        JOIN ps.presentation p
        JOIN ps.timeBlock tb
        JOIN tb.conferenceDay cd

        WHERE p.congress.code = :congressCode

          AND (
                :dayCode IS NULL
                OR cd.code = :dayCode
          )

          AND (
                :timeBlockCode IS NULL
                OR tb.code = :timeBlockCode
          )

          AND (
                :active IS NULL
                OR ps.isActive = :active
          )
        """,
        countQuery = """
        SELECT COUNT(ps)
        FROM PresentationSessionJpaEntity ps

        JOIN ps.presentation p
        JOIN ps.timeBlock tb
        JOIN tb.conferenceDay cd

        WHERE p.congress.code = :congressCode

          AND (
                :dayCode IS NULL
                OR cd.code = :dayCode
          )

          AND (
                :timeBlockCode IS NULL
                OR tb.code = :timeBlockCode
          )

          AND (
                :active IS NULL
                OR ps.isActive = :active
          )
        """
    )
    fun search(
        @Param("congressCode")
        congressCode: UUID,

        @Param("dayCode")
        dayCode: UUID?,

        @Param("timeBlockCode")
        timeBlockCode: UUID?,

        @Param("active")
        active: Boolean?,

        pageable: Pageable
    ): Page<PresentationSessionJpaEntity>

    @Query(
        """
    SELECT ps
    FROM PresentationSessionJpaEntity ps

    JOIN FETCH ps.presentation presentation
    JOIN FETCH presentation.congress congress

    JOIN FETCH ps.timeBlock tb
    JOIN FETCH tb.conferenceDay cd

    JOIN FETCH ps.location location

    WHERE tb.id = :timeBlockId
      AND ps.isActive = true
      AND presentation.isActive = true
      AND location.isActive = true

    ORDER BY location.name ASC,
             presentation.title ASC
    """
    )
    fun findActiveByTimeBlockIdWithDetails(
        @Param("timeBlockId")
        timeBlockId: Long
    ): List<PresentationSessionJpaEntity>

    @Query(
        """
        SELECT ps
        FROM PresentationSessionJpaEntity ps
        JOIN FETCH ps.presentation presentation
        JOIN FETCH presentation.congress congress
        JOIN FETCH ps.timeBlock tb
        JOIN FETCH tb.conferenceDay cd
        JOIN FETCH ps.location location
        WHERE congress.code = :congressCode
        ORDER BY cd.date ASC, tb.startTime ASC, presentation.title ASC
        """
    )
    fun findAllByCongressCodeWithDetails(
        @Param("congressCode")
        congressCode: UUID
    ): List<PresentationSessionJpaEntity>
}