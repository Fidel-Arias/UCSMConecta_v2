package com.ucsm.conecta.ucsmconecta.timeblock.infraestructure.persistence

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.LocalTime
import java.util.UUID

interface TimeBlockJpaRepository :
    JpaRepository<TimeBlockJpaEntity, Long> {

    fun existsByConferenceDayIdAndStartTimeAndEndTime(
        conferenceDayId: Long,
        startTime: LocalTime,
        endTime: LocalTime
    ): Boolean

    @Query(
        """
        SELECT tb
        FROM TimeBlockJpaEntity tb

        JOIN FETCH tb.conferenceDay cd
        JOIN FETCH cd.congress c

        WHERE tb.code = :timeBlockCode
          AND cd.code = :dayCode
          AND c.code = :congressCode
        """
    )
    fun findByCodeWithContext(
        @Param("timeBlockCode")
        timeBlockCode: UUID,

        @Param("dayCode")
        dayCode: UUID,

        @Param("congressCode")
        congressCode: UUID
    ): TimeBlockJpaEntity?

    @Query(
        value = """
        SELECT tb
        FROM TimeBlockJpaEntity tb
        WHERE tb.conferenceDay.code = :dayCode
          AND tb.conferenceDay.congress.code = :congressCode
          AND (
                :active IS NULL
                OR tb.isActive = :active
          )
        """,
        countQuery = """
        SELECT COUNT(tb)
        FROM TimeBlockJpaEntity tb
        WHERE tb.conferenceDay.code = :dayCode
          AND tb.conferenceDay.congress.code = :congressCode
          AND (
                :active IS NULL
                OR tb.isActive = :active
          )
        """
    )
    fun findByContext(
        @Param("congressCode")
        congressCode: UUID,

        @Param("dayCode")
        dayCode: UUID,

        @Param("active")
        active: Boolean?,

        pageable: Pageable
    ): Page<TimeBlockJpaEntity>

    @Query(
        """
    SELECT tb
    FROM TimeBlockJpaEntity tb

    JOIN FETCH tb.conferenceDay cd
    JOIN FETCH cd.congress c

    WHERE tb.code = :timeBlockCode
      AND c.code = :congressCode
    """
    )
    fun findByCodeAndCongressCode(
        @Param("timeBlockCode")
        timeBlockCode: UUID,

        @Param("congressCode")
        congressCode: UUID
    ): TimeBlockJpaEntity?

    @Query(
        """
    SELECT tb
    FROM TimeBlockJpaEntity tb

    JOIN FETCH tb.conferenceDay cd
    JOIN FETCH cd.congress congress

    WHERE cd.id = :conferenceDayId
      AND tb.isActive = true

    ORDER BY tb.startTime ASC
    """
    )
    fun findActiveByConferenceDayId(
        @Param("conferenceDayId")
        conferenceDayId: Long
    ): List<TimeBlockJpaEntity>
}