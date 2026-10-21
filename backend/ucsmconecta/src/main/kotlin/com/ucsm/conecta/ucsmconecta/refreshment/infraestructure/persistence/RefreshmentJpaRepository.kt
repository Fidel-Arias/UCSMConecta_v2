package com.ucsm.conecta.ucsmconecta.refreshment.infraestructure.persistence

import com.ucsm.conecta.ucsmconecta.refreshment.domain.RefreshmentStatus
import jakarta.persistence.LockModeType
import jakarta.persistence.QueryHint
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.jpa.repository.QueryHints
import org.springframework.data.repository.query.Param
import java.time.Instant
import java.util.UUID

interface RefreshmentJpaRepository :
    JpaRepository<RefreshmentJpaEntity, Long> {

    fun countByParticipantCongressIdAndStatus(
        participantCongressId: Long,
        status: RefreshmentStatus
    ): Long

    fun countByParticipantCongressIdAndStatusAndDeliveredAtGreaterThanEqualAndDeliveredAtLessThan(
        participantCongressId: Long,
        status: RefreshmentStatus,
        start: Instant,
        end: Instant
    ): Long

    @Query(
        """
        SELECT r
        FROM RefreshmentJpaEntity r

        JOIN FETCH r.participantCongress pc
        JOIN FETCH pc.participant p
        JOIN FETCH p.person person
        JOIN FETCH pc.congress c

        WHERE r.code = :refreshmentCode
          AND c.code = :congressCode
        """
    )
    fun findByCodeAndCongressCodeWithDetails(
        @Param("refreshmentCode")
        refreshmentCode: UUID,

        @Param("congressCode")
        congressCode: UUID
    ): RefreshmentJpaEntity?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000"))
    @Query(
        """
        SELECT r
        FROM RefreshmentJpaEntity r
        JOIN r.participantCongress pc
        JOIN pc.congress c
        WHERE r.code = :refreshmentCode
          AND c.code = :congressCode
        """
    )
    fun findByCodeAndCongressCodeForUpdate(
        @Param("refreshmentCode")
        refreshmentCode: UUID,

        @Param("congressCode")
        congressCode: UUID
    ): RefreshmentJpaEntity?

    @Query(
        """
        SELECT r
        FROM RefreshmentJpaEntity r
        JOIN r.participantCongress pc
        WHERE pc.congress.code = :congressCode
          AND (
                :status IS NULL
                OR r.status = :status
          )
        """
    )
    fun findByCongress(
        @Param("congressCode")
        congressCode: UUID,

        @Param("status")
        status: RefreshmentStatus?,

        pageable: Pageable
    ): Page<RefreshmentJpaEntity>

    @Query(
        """
    SELECT r
    FROM RefreshmentJpaEntity r

    JOIN FETCH r.participantCongress pc
    JOIN FETCH pc.congress congress

    WHERE pc.id = :participantCongressId
      AND congress.code = :congressCode

    ORDER BY r.deliveredAt DESC
    """
    )
    fun findAllByParticipantCongressIdAndCongressCodeWithDetails(
        @Param("participantCongressId")
        participantCongressId: Long,

        @Param("congressCode")
        congressCode: UUID
    ): List<RefreshmentJpaEntity>

    @Query(
        """
        SELECT r
        FROM RefreshmentJpaEntity r
        JOIN FETCH r.participantCongress pc
        JOIN FETCH pc.congress c
        JOIN FETCH pc.participant pt
        JOIN FETCH pt.person person
        JOIN FETCH pt.participantType ptype
        JOIN FETCH pt.professionalSchool pschool
        WHERE c.code = :congressCode
          AND (:status IS NULL OR r.status = :status)
        ORDER BY r.deliveredAt DESC
        """
    )
    fun findRefreshmentsByCongressWithDetails(
        @Param("congressCode")
        congressCode: UUID,
        @Param("status")
        status: RefreshmentStatus?
    ): List<RefreshmentJpaEntity>
}