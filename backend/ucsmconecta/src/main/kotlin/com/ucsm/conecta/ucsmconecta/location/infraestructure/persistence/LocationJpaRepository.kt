package com.ucsm.conecta.ucsmconecta.location.infraestructure.persistence

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface LocationJpaRepository :
    JpaRepository<LocationJpaEntity, Long> {

    fun findByCode(
        code: UUID
    ): LocationJpaEntity?

    @Query(
        """
        SELECT l
        FROM LocationJpaEntity l
        WHERE (
            LOWER(l.name)
                LIKE CONCAT('%', :search, '%')
            OR LOWER(l.description)
                LIKE CONCAT('%', :search, '%')
        )
        AND (
            :active IS NULL
            OR l.isActive = :active
        )
        """
    )
    fun searchWithText(
        @Param("search")
        search: String,

        @Param("active")
        active: Boolean?,

        pageable: Pageable
    ): Page<LocationJpaEntity>

    @Query(
        """
        SELECT l
        FROM LocationJpaEntity l
        WHERE (
            :active IS NULL
            OR l.isActive = :active
        )
        """
    )
    fun searchWithoutText(
        @Param("active")
        active: Boolean?,

        pageable: Pageable
    ): Page<LocationJpaEntity>
}