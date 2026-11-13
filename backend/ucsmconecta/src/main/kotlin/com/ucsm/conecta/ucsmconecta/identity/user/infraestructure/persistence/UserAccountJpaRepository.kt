package com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface UserAccountJpaRepository :
    JpaRepository<UserAccountJpaEntity, Long> {

    fun findByCode(
        code: UUID
    ): UserAccountJpaEntity?

    fun findByPersonId(
        personId: Long
    ): UserAccountJpaEntity?

    @Query(
        """
        SELECT u
        FROM UserAccountJpaEntity u
        JOIN FETCH u.person p
        WHERE u.code = :code
        """
    )
    fun findByCodeWithPerson(
        @Param("code")
        code: UUID
    ): UserAccountJpaEntity?

    @Query(
        """
        SELECT u
        FROM UserAccountJpaEntity u
        JOIN FETCH u.person p
        WHERE LOWER(p.email) = LOWER(:identifier)
           OR p.documentNumber = :identifier
        """
    )
    fun findByIdentifier(
        @Param("identifier")
        identifier: String
    ): UserAccountJpaEntity?

    @Query(
        value = """
            SELECT DISTINCT u.*
            FROM ucsm.user_account u
            INNER JOIN ucsm.person p ON p.id = u.person_id
            LEFT JOIN ucsm.user_role ur ON ur.user_id = u.id
            LEFT JOIN ucsm.role r1 ON r1.id = ur.role_id
            LEFT JOIN ucsm.congress_user_role cur ON cur.user_id = u.id
            LEFT JOIN ucsm.role r2 ON r2.id = cur.role_id
            WHERE (r1.role_key IN ('SUPER_ADMIN', 'ADMIN', 'ORGANIZER') OR r2.role_key IN ('ADMIN', 'ORGANIZER') OR ur.id IS NOT NULL OR cur.id IS NOT NULL)
              AND (
                  :search IS NULL OR :search = '' OR
                  p.document_number LIKE CONCAT('%', :search, '%') OR
                  p.names ILIKE CONCAT('%', :search, '%') OR
                  p.paternal_surname ILIKE CONCAT('%', :search, '%') OR
                  p.maternal_surname ILIKE CONCAT('%', :search, '%') OR
                  p.email ILIKE CONCAT('%', :search, '%')
              )
              AND (
                  CAST(:active AS boolean) IS NULL OR u.is_active = :active
              )
            ORDER BY u.id DESC
        """,
        countQuery = """
            SELECT COUNT(DISTINCT u.id)
            FROM ucsm.user_account u
            INNER JOIN ucsm.person p ON p.id = u.person_id
            LEFT JOIN ucsm.user_role ur ON ur.user_id = u.id
            LEFT JOIN ucsm.role r1 ON r1.id = ur.role_id
            LEFT JOIN ucsm.congress_user_role cur ON cur.user_id = u.id
            LEFT JOIN ucsm.role r2 ON r2.id = cur.role_id
            WHERE (r1.role_key IN ('SUPER_ADMIN', 'ADMIN', 'ORGANIZER') OR r2.role_key IN ('ADMIN', 'ORGANIZER') OR ur.id IS NOT NULL OR cur.id IS NOT NULL)
              AND (
                  :search IS NULL OR :search = '' OR
                  p.document_number LIKE CONCAT('%', :search, '%') OR
                  p.names ILIKE CONCAT('%', :search, '%') OR
                  p.paternal_surname ILIKE CONCAT('%', :search, '%') OR
                  p.maternal_surname ILIKE CONCAT('%', :search, '%') OR
                  p.email ILIKE CONCAT('%', :search, '%')
              )
              AND (
                  CAST(:active AS boolean) IS NULL OR u.is_active = :active
              )
        """,
        nativeQuery = true
    )
    fun findAdminUserAccounts(
        @Param("search") search: String?,
        @Param("active") active: Boolean?,
        pageable: org.springframework.data.domain.Pageable
    ): org.springframework.data.domain.Page<UserAccountJpaEntity>

    /** Suma un intento fallido de forma atómica; al llegar a [maxAttempts] bloquea la cuenta hasta [lockUntil] y reinicia el contador. */
    @Modifying(clearAutomatically = true)
    @Query(
        """
        UPDATE UserAccountJpaEntity u
        SET u.failedLoginAttempts = CASE WHEN u.failedLoginAttempts + 1 >= :maxAttempts THEN 0 ELSE u.failedLoginAttempts + 1 END,
            u.lockedUntil = CASE WHEN u.failedLoginAttempts + 1 >= :maxAttempts THEN :lockUntil ELSE u.lockedUntil END
        WHERE u.id = :id
        """
    )
    fun registerFailedLogin(
        @Param("id") id: Long,
        @Param("maxAttempts") maxAttempts: Int,
        @Param("lockUntil") lockUntil: java.time.Instant
    ): Int

    @Modifying(clearAutomatically = true)
    @Query(
        """
        UPDATE UserAccountJpaEntity u
        SET u.failedLoginAttempts = 0, u.lockedUntil = NULL
        WHERE u.code = :userCode AND (u.failedLoginAttempts <> 0 OR u.lockedUntil IS NOT NULL)
        """
    )
    fun clearFailedLogins(@Param("userCode") userCode: UUID): Int

    @Query("SELECT u.lockedUntil FROM UserAccountJpaEntity u WHERE u.id = :id")
    fun findLockedUntil(@Param("id") id: Long): java.time.Instant?
}
