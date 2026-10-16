package com.ucsm.conecta.ucsmconecta.attendance.api.dto

import jakarta.validation.constraints.NotNull
import java.util.UUID

data class CreateAttendanceRequest(

    @field:NotNull
    val presentationRegistrationCode: UUID
)