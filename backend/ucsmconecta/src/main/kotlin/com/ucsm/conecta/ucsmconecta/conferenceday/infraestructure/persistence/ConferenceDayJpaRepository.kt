package com.ucsm.conecta.ucsmconecta.conferenceday.infraestructure.persistence

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.LocalDate
import java.util.UUID

interface ConferenceDayJpaRepository :
    JpaRepository<ConferenceDayJpaEntity, Long> {

    fun existsByCongressIdAndDate(
        congressId: Long,
        date: LocalDate
    ): Boolean

    @Query(
        """
        SELECT cd
        FROM ConferenceDayJpaEntity cd
        JOIN FETCH cd.congress c
        JOIN FETCH c.professionalSchool ps
        WHERE cd.code = :dayCode
          AND c.code = :congressCode
        """
    )
    fun findByCodeAndCongressCode(
        @Param("dayCode")
        dayCode: UUID,

        @Param("congressCode")
        congressCode: UUID
    ): ConferenceDayJpaEntity?

    @Query(
        value = """
            SELECT cd
            FROM ConferenceDayJpaEntity cd
            WHERE cd.congress.code = :congressCode
              AND (
                    :active IS NULL
                    OR cd.isActive = :active
              )
        """,
        countQuery = """
            SELECT COUNT(cd)
            FROM ConferenceDayJpaEntity cd
            WHERE cd.congress.code = :congressCode
              AND (
                    :active IS NULL
                    OR cd.isActive = :active
              )
        """
    )
    fun findByCongressCode(
        @Param("congressCode")
        congressCode: UUID,

        @Param("active")
        active: Boolean?,

        pageable: Pageable
    ): Page<ConferenceDayJpaEntity>

    @Query(
        """
    SELECT cd
    FROM ConferenceDayJpaEntity cd

    JOIN FETCH cd.congress congress

    WHERE congress.code = :congressCode
      AND cd.isActive = true

    ORDER BY cd.date ASC
    """
    )
    fun findActiveByCongressCode(
        @Param("congressCode")
        congressCode: UUID
    ): List<ConferenceDayJpaEntity>
}