package com.ucsm.conecta.ucsmconecta.identity.role.api.dto

import java.util.UUID

data class RoleResponse(
    val code: UUID,
    val roleKey: String,
    val name: String,
    val scope: String,
    val description: String?
)
