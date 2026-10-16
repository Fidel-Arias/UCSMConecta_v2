package com.ucsm.conecta.ucsmconecta.admin.api.dto

import java.util.UUID

data class UpdateAdminRequest(
    val names: String? = null,
    val paternalSurname: String? = null,
    val maternalSurname: String? = null,
    val email: String? = null,
    val password: String? = null,
    val isActive: Boolean? = null,
    val congressRoles: List<CongressRoleAssignmentInput>? = null,
    val congressCodes: List<UUID>? = null
)
