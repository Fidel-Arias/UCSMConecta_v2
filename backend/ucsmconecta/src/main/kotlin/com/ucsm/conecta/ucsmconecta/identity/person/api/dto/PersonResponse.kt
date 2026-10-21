package com.ucsm.conecta.ucsmconecta.identity.person.api.dto

import java.time.Instant
import java.util.UUID

data class PersonResponse(

    val code: UUID,

    val names: String,

    val paternalSurname: String,

    val maternalSurname: String?,

    val fullName: String,

    val documentNumber: String,

    val email: String?,

    val isActive: Boolean,

    val createdAt: Instant,

    val updatedAt: Instant?
)