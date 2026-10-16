package com.ucsm.conecta.ucsmconecta.timeblock.api.dto

import java.time.LocalTime

data class UpdateTimeBlockRequest(

    val startTime: LocalTime? = null,

    val endTime: LocalTime? = null,

    val isActive: Boolean? = null
)