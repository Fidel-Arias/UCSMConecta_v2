package com.ucsm.conecta.ucsmconecta.identity.person.api.dto

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class CreatePersonRequest(

    @field:NotBlank
    @field:Size(
        min = 2,
        max = 100
    )
    val names: String,

    @field:NotBlank
    @field:Size(
        min = 2,
        max = 100
    )
    val paternalSurname: String,

    @field:Size(
        min = 2,
        max = 100
    )
    val maternalSurname: String? = null,

    @field:NotBlank
    @field:Size(
        min = 6,
        max = 20
    )
    @field:Pattern(
        regexp = "^[A-Za-z0-9-]+$",
        message = "El número de documento contiene caracteres inválidos"
    )
    val documentNumber: String,

    @field:Email
    @field:Size(
        max = 254
    )
    val email: String? = null,

    @field:Size(
        min = 6,
        max = 100
    )
    val password: String? = null
)