package com.ucsm.conecta.ucsmconecta.presentation.infraestructure.persistence

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface PresentationJpaRepository :
    JpaRepository<PresentationJpaEntity, Long> {

    @Query(
        """
        SELECT p
        FROM PresentationJpaEntity p
        JOIN FETCH p.congress c
        JOIN FETCH c.professionalSchool ps
        WHERE p.code = :presentationCode
          AND c.code = :congressCode
        """
    )
    fun findByCodeAndCongressCode(
        @Param("presentationCode")
        presentationCode: UUID,

        @Param("congressCode")
        congressCode: UUID
    ): PresentationJpaEntity?

    @Query(
        """
        SELECT p
        FROM PresentationJpaEntity p
        WHERE p.congress.code = :congressCode
          AND (
                LOWER(p.title)
                    LIKE CONCAT('%', :search, '%')
                OR LOWER(p.description)
                    LIKE CONCAT('%', :search, '%')
          )
          AND (
                :active IS NULL
                OR p.isActive = :active
          )
        """
    )
    fun searchWithText(
        @Param("congressCode")
        congressCode: UUID,

        @Param("search")
        search: String,

        @Param("active")
        active: Boolean?,

        pageable: Pageable
    ): Page<PresentationJpaEntity>

    @Query(
        """
        SELECT p
        FROM PresentationJpaEntity p
        WHERE p.congress.code = :congressCode
          AND (
                :active IS NULL
                OR p.isActive = :active
          )
        """
    )
    fun searchWithoutText(
        @Param("congressCode")
        congressCode: UUID,

        @Param("active")
        active: Boolean?,

        pageable: Pageable
    ): Page<PresentationJpaEntity>
}