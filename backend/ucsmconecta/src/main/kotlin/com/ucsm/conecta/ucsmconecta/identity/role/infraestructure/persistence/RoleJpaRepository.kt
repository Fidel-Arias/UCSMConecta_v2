package com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface RoleJpaRepository :
    JpaRepository<RoleJpaEntity, Long> {

    fun findByCode(
        code: UUID
    ): RoleJpaEntity?

    fun findByRoleKey(
        roleKey: String
    ): RoleJpaEntity?
}