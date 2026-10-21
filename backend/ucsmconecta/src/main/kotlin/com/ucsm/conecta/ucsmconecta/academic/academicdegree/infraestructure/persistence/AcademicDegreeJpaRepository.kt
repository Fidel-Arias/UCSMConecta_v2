package com.ucsm.conecta.ucsmconecta.academic.academicdegree.infraestructure.persistence

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface AcademicDegreeJpaRepository :
    JpaRepository<AcademicDegreeJpaEntity, Long> {

    fun findByCode(
        code: UUID
    ): AcademicDegreeJpaEntity?

    fun existsByDegreeKeyIgnoreCase(
        degreeKey: String
    ): Boolean

    @Query(
        """
        SELECT ad
        FROM AcademicDegreeJpaEntity ad
        WHERE (
            LOWER(ad.degreeKey)
                LIKE CONCAT('%', :search, '%')
            OR LOWER(ad.description)
                LIKE CONCAT('%', :search, '%')
        )
        AND (
            :active IS NULL
            OR ad.isActive = :active
        )
        """
    )
    fun searchWithText(
        @Param("search")
        search: String,

        @Param("active")
        active: Boolean?,

        pageable: Pageable
    ): Page<AcademicDegreeJpaEntity>

    @Query(
        """
        SELECT ad
        FROM AcademicDegreeJpaEntity ad
        WHERE (
            :active IS NULL
            OR ad.isActive = :active
        )
        """
    )
    fun searchWithoutText(
        @Param("active")
        active: Boolean?,

        pageable: Pageable
    ): Page<AcademicDegreeJpaEntity>
}