package com.ucsm.conecta.ucsmconecta.academic.professionalschool.infraestructure.persistence

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface ProfessionalSchoolJpaRepository :
    JpaRepository<ProfessionalSchoolJpaEntity, Long> {

    fun findByCode(
        code: UUID
    ): ProfessionalSchoolJpaEntity?

    fun existsBySchoolKeyIgnoreCase(
        schoolKey: String
    ): Boolean

    fun findBySchoolKeyIgnoreCase(
        schoolKey: String
    ): ProfessionalSchoolJpaEntity?

    fun findByNameIgnoreCase(
        name: String
    ): ProfessionalSchoolJpaEntity?

    @Query(
        """
        SELECT ps
        FROM ProfessionalSchoolJpaEntity ps
        WHERE (
            LOWER(ps.schoolKey) LIKE CONCAT('%', :search, '%')
            OR LOWER(ps.name) LIKE CONCAT('%', :search, '%')
        )
        AND (
            :active IS NULL
            OR ps.isActive = :active
        )
        """
    )
    fun searchWithText(
        @Param("search")
        search: String,

        @Param("active")
        active: Boolean?,

        pageable: Pageable
    ): Page<ProfessionalSchoolJpaEntity>

    @Query(
        """
        SELECT ps
        FROM ProfessionalSchoolJpaEntity ps
        WHERE (
            :active IS NULL
            OR ps.isActive = :active
        )
        """
    )
    fun searchWithoutText(
        @Param("active")
        active: Boolean?,

        pageable: Pageable
    ): Page<ProfessionalSchoolJpaEntity>
}