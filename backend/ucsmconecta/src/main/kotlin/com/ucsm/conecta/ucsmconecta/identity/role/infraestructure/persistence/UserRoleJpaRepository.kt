package com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface UserRoleJpaRepository :
    JpaRepository<UserRoleJpaEntity, Long> {

    @Query(
        """
        SELECT ur
        FROM UserRoleJpaEntity ur
        JOIN FETCH ur.role r
        WHERE ur.user.id = :userId
          AND r.isActive = true
        """
    )
    fun findActiveRolesByUserId(
        @Param("userId")
        userId: Long
    ): List<UserRoleJpaEntity>
}