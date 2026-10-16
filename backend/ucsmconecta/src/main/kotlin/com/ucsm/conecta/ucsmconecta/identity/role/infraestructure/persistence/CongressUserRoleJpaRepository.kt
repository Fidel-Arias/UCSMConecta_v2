package com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface CongressUserRoleJpaRepository : JpaRepository<CongressUserRoleJpaEntity, Long> {

    @Query(
        """
        SELECT cur
        FROM CongressUserRoleJpaEntity cur
        JOIN FETCH cur.congress c
        JOIN FETCH cur.role r
        WHERE cur.user.id = :userId
        """
    )
    fun findByUserId(@Param("userId") userId: Long): List<CongressUserRoleJpaEntity>

    @Query(
        """
        SELECT cur
        FROM CongressUserRoleJpaEntity cur
        JOIN FETCH cur.congress c
        JOIN FETCH cur.role r
        WHERE cur.user.id = :userId
          AND cur.isActive = true
        """
    )
    fun findActiveByUserId(@Param("userId") userId: Long): List<CongressUserRoleJpaEntity>

    @Query(
        """
        SELECT cur
        FROM CongressUserRoleJpaEntity cur
        WHERE cur.user.id = :userId
          AND cur.congress.id = :congressId
          AND cur.role.id = :roleId
        """
    )
    fun findByUserIdAndCongressIdAndRoleId(
        @Param("userId") userId: Long,
        @Param("congressId") congressId: Long,
        @Param("roleId") roleId: Long
    ): CongressUserRoleJpaEntity?
}
