package com.ucsm.conecta.ucsmconecta.me.api.dto

import jakarta.validation.constraints.NotNull
import java.util.UUID

data class CreateMyRegistrationRequest(

    @field:NotNull
    val presentationSessionCode: UUID
)