package com.ucsm.conecta.ucsmconecta.admin.api.dto

import java.util.UUID

data class AdminUserResponse(
    val userCode: UUID,
    val personCode: UUID,
    val names: String,
    val paternalSurname: String,
    val maternalSurname: String?,
    val fullName: String,
    val documentNumber: String,
    val email: String?,
    val isActive: Boolean,
    val roles: Set<String>,
    val assignedCongresses: List<AdminCongressSummary>
)

data class AdminCongressSummary(
    val code: UUID,
    val acronym: String,
    val name: String,
    val roleKey: String,
    val roleName: String
)
