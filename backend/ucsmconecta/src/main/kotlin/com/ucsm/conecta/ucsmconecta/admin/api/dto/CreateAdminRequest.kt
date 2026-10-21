package com.ucsm.conecta.ucsmconecta.admin.api.dto

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import java.util.UUID

data class CongressRoleAssignmentInput(
    val congressCode: UUID,
    val roleKey: String = "ADMIN"
)

data class CreateAdminRequest(
    @field:NotBlank(message = "El nombre es obligatorio")
    val names: String,

    @field:NotBlank(message = "El apellido paterno es obligatorio")
    val paternalSurname: String,

    val maternalSurname: String? = null,

    @field:NotBlank(message = "El número de documento es obligatorio")
    val documentNumber: String,

    @field:NotBlank(message = "El correo electrónico es obligatorio")
    @field:Email(message = "El correo electrónico no es válido")
    val email: String,

    val password: String? = null,

    val congressRoles: List<CongressRoleAssignmentInput> = emptyList(),

    val congressCodes: List<UUID> = emptyList()
)
