package com.ucsm.conecta.ucsmconecta.auth.api.dto

import java.util.UUID

data class CurrentUserResponse(
    val userCode: UUID,
    val personCode: UUID,

    val email: String?,
    val documentNumber: String,

    val fullName: String,

    val roles: Set<String>,

    /**
     * Escuela profesional del congreso donde el usuario tiene un rol activo (se prefiere un congreso
     * activo). Es opcional: null si no aplica o si la autenticación no es por token OAuth2.
     */
    val professionalSchool: ProfessionalSchoolSummary? = null
) {

    data class ProfessionalSchoolSummary(
        val code: UUID,
        val schoolKey: String,
        val name: String
    )
}