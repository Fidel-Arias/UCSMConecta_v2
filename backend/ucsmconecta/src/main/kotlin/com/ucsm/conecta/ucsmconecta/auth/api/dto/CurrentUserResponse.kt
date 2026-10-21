package com.ucsm.conecta.ucsmconecta.auth.api.dto

import java.util.UUID

data class CurrentUserResponse(
    val userCode: UUID,
    val personCode: UUID,

    val email: String?,
    val documentNumber: String,

    val fullName: String,

    val roles: Set<String>
)