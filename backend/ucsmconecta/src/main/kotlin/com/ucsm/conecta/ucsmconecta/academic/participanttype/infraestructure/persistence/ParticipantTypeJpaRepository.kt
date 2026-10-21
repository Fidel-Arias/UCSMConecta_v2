package com.ucsm.conecta.ucsmconecta.academic.participanttype.infraestructure.persistence

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface ParticipantTypeJpaRepository :
    JpaRepository<ParticipantTypeJpaEntity, Long> {

    fun findByCode(
        code: UUID
    ): ParticipantTypeJpaEntity?

    fun existsByTypeKeyIgnoreCase(
        typeKey: String
    ): Boolean

    fun findByTypeKeyIgnoreCase(
        typeKey: String
    ): ParticipantTypeJpaEntity?

    /*
     * Cuando existe texto de búsqueda.
     *
     * search NUNCA llega null aquí, evitando
     * el problema PostgreSQL text ~~ bytea.
     */
    @Query(
        """
        SELECT pt
        FROM ParticipantTypeJpaEntity pt
        WHERE (
            LOWER(pt.typeKey)
                LIKE CONCAT('%', :search, '%')
            OR LOWER(pt.description)
                LIKE CONCAT('%', :search, '%')
        )
        AND (
            :active IS NULL
            OR pt.isActive = :active
        )
        """
    )
    fun searchWithText(
        @Param("search")
        search: String,

        @Param("active")
        active: Boolean?,

        pageable: Pageable
    ): Page<ParticipantTypeJpaEntity>

    /*
     * Cuando no existe texto de búsqueda.
     */
    @Query(
        """
        SELECT pt
        FROM ParticipantTypeJpaEntity pt
        WHERE (
            :active IS NULL
            OR pt.isActive = :active
        )
        """
    )
    fun searchWithoutText(
        @Param("active")
        active: Boolean?,

        pageable: Pageable
    ): Page<ParticipantTypeJpaEntity>
}