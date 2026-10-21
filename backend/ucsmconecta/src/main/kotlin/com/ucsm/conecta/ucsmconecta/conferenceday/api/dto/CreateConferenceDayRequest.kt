package com.ucsm.conecta.ucsmconecta.conferenceday.api.dto

import jakarta.validation.constraints.NotNull
import java.time.LocalDate

data class CreateConferenceDayRequest(

    @field:NotNull
    val date: LocalDate
)