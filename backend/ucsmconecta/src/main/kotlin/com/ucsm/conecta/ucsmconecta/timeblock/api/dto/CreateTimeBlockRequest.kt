package com.ucsm.conecta.ucsmconecta.timeblock.api.dto

import jakarta.validation.constraints.NotNull
import java.time.LocalTime

data class CreateTimeBlockRequest(

    @field:NotNull
    val startTime: LocalTime,

    @field:NotNull
    val endTime: LocalTime
)