package com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface CongressJpaRepository :
    JpaRepository<CongressJpaEntity, Long> {

    @Query(
        """
        SELECT c
        FROM CongressJpaEntity c
        JOIN FETCH c.professionalSchool ps
        WHERE c.code = :code
        """
    )
    fun findByCodeWithProfessionalSchool(
        @Param("code")
        code: UUID
    ): CongressJpaEntity?

    fun findByCode(
        code: UUID
    ): CongressJpaEntity?

    fun existsByCode(
        code: UUID
    ): Boolean

    fun existsByAcronymIgnoreCase(
        acronym: String
    ): Boolean

    @Query(
        """
        SELECT c
        FROM CongressJpaEntity c
        JOIN FETCH c.professionalSchool ps
        ORDER BY c.startDate DESC
        """
    )
    fun findAllWithProfessionalSchool():
            List<CongressJpaEntity>
}