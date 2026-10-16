package com.ucsm.conecta.ucsmconecta.identity.person.infraestructure.persistence

import com.ucsm.conecta.ucsmconecta.identity.person.infraestructure.persistence.PersonJpaEntity
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface PersonJpaRepository :
    JpaRepository<PersonJpaEntity, Long> {

    fun findByCode(
        code: UUID
    ): PersonJpaEntity?

    fun findByDocumentNumber(
        documentNumber: String
    ): PersonJpaEntity?

    fun findByEmailIgnoreCase(
        email: String
    ): PersonJpaEntity?

    fun existsByDocumentNumber(
        documentNumber: String
    ): Boolean

    fun existsByDocumentNumberAndIdNot(
        documentNumber: String,
        id: Long
    ): Boolean

    fun existsByEmailIgnoreCase(
        email: String
    ): Boolean

    fun existsByEmailIgnoreCaseAndIdNot(
        email: String,
        id: Long
    ): Boolean

    /*
     * Con texto.
     *
     * Usamos ILIKE directamente sobre las columnas de nombres/apellidos
     * para aprovechar los índices gin_trgm_ops existentes.
     */
    @Query(
        value = """
            SELECT p.*
            FROM ucsm.person p
            WHERE (
                p.document_number LIKE CONCAT('%', :search, '%')
                OR p.names ILIKE CONCAT('%', :search, '%')
                OR p.paternal_surname ILIKE CONCAT('%', :search, '%')
                OR p.maternal_surname ILIKE CONCAT('%', :search, '%')
                OR p.email ILIKE CONCAT('%', :search, '%')
            )
            AND (
                CAST(:active AS boolean) IS NULL
                OR p.is_active = :active
            )
            ORDER BY
                p.paternal_surname,
                p.maternal_surname NULLS LAST,
                p.names
        """,
        countQuery = """
            SELECT COUNT(*)
            FROM ucsm.person p
            WHERE (
                p.document_number LIKE CONCAT('%', :search, '%')
                OR p.names ILIKE CONCAT('%', :search, '%')
                OR p.paternal_surname ILIKE CONCAT('%', :search, '%')
                OR p.maternal_surname ILIKE CONCAT('%', :search, '%')
                OR p.email ILIKE CONCAT('%', :search, '%')
            )
            AND (
                CAST(:active AS boolean) IS NULL
                OR p.is_active = :active
            )
        """,
        nativeQuery = true
    )
    fun searchWithText(
        @Param("search")
        search: String,

        @Param("active")
        active: Boolean?,

        pageable: Pageable
    ): Page<PersonJpaEntity>

    /*
     * Sin texto.
     *
     * Lo mantenemos separado para no volver a introducir
     * problemas de parámetros nullable en LIKE.
     */
    @Query(
        value = """
            SELECT p.*
            FROM ucsm.person p
            WHERE (
                CAST(:active AS boolean) IS NULL
                OR p.is_active = :active
            )
            ORDER BY
                p.paternal_surname,
                p.maternal_surname NULLS LAST,
                p.names
        """,
        countQuery = """
            SELECT COUNT(*)
            FROM ucsm.person p
            WHERE (
                CAST(:active AS boolean) IS NULL
                OR p.is_active = :active
            )
        """,
        nativeQuery = true
    )
    fun searchWithoutText(
        @Param("active")
        active: Boolean?,

        pageable: Pageable
    ): Page<PersonJpaEntity>
}