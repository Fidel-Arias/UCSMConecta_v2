package com.ucsm.conecta.ucsmconecta.identity.role.api

import com.ucsm.conecta.ucsmconecta.identity.role.api.dto.RoleResponse
import com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence.RoleJpaRepository
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v2/roles")
class RoleController(
    private val roleRepository: RoleJpaRepository
) {

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'ORGANIZER')")
    fun getAllRoles(): List<RoleResponse> {
        return roleRepository.findAll()
            .filter { it.isActive }
            .map { role ->
                RoleResponse(
                    code = role.code,
                    roleKey = role.roleKey,
                    name = role.name,
                    scope = role.scope,
                    description = role.description
                )
            }
    }
}
