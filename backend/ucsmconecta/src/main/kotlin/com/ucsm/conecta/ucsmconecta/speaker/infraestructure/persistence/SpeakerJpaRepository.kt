package com.ucsm.conecta.ucsmconecta.speaker.infraestructure.persistence

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface SpeakerJpaRepository :
    JpaRepository<SpeakerJpaEntity, Long> {

    @Query(
        """
        SELECT s
        FROM SpeakerJpaEntity s
        LEFT JOIN FETCH s.academicDegree ad
        WHERE s.code = :code
        """
    )
    fun findByCodeWithAcademicDegree(
        @Param("code")
        code: UUID
    ): SpeakerJpaEntity?

    @Query(
        """
        SELECT s
        FROM SpeakerJpaEntity s
        WHERE (
            LOWER(s.names)
                LIKE CONCAT('%', :search, '%')
            OR LOWER(s.paternalSurname)
                LIKE CONCAT('%', :search, '%')
            OR LOWER(s.maternalSurname)
                LIKE CONCAT('%', :search, '%')
        )
        AND (
            :active IS NULL
            OR s.isActive = :active
        )
        """
    )
    fun searchWithText(
        @Param("search")
        search: String,

        @Param("active")
        active: Boolean?,

        pageable: Pageable
    ): Page<SpeakerJpaEntity>

    @Query(
        """
        SELECT s
        FROM SpeakerJpaEntity s
        WHERE (
            :active IS NULL
            OR s.isActive = :active
        )
        """
    )
    fun searchWithoutText(
        @Param("active")
        active: Boolean?,

        pageable: Pageable
    ): Page<SpeakerJpaEntity>
}