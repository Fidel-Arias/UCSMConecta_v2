package com.ucsm.conecta.ucsmconecta.attendance.api.dto

import jakarta.validation.constraints.Size

data class CancelAttendanceRequest(

    @field:Size(
        max = 255
    )
    val reason: String? = null
)