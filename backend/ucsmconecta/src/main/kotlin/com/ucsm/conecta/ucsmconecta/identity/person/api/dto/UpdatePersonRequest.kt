package com.ucsm.conecta.ucsmconecta.identity.person.api.dto

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class UpdatePersonRequest(

    @field:Size(
        min = 2,
        max = 100
    )
    val names: String? = null,

    @field:Size(
        min = 2,
        max = 100
    )
    val paternalSurname: String? = null,

    /*
     * Si quieres borrar el apellido materno enviando null,
     * PATCH con DTO nullable no distingue "no enviado" de
     * "enviado explícitamente null".
     *
     * Lo resolveremos después si ese caso es necesario.
     */
    @field:Size(
        min = 2,
        max = 100
    )
    val maternalSurname: String? = null,

    @field:Size(
        min = 6,
        max = 20
    )
    @field:Pattern(
        regexp = "^[A-Za-z0-9-]+$",
        message =
            "El número de documento contiene caracteres inválidos"
    )
    val documentNumber: String? = null,

    @field:Email
    @field:Size(
        max = 254
    )
    val email: String? = null,

    val isActive: Boolean? = null
)