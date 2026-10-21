package com.ucsm.conecta.ucsmconecta.me.api.dto

import jakarta.validation.constraints.NotNull
import java.util.UUID

data class SwitchMyRegistrationRequest(

    @field:NotNull
    val presentationSessionCode: UUID
)