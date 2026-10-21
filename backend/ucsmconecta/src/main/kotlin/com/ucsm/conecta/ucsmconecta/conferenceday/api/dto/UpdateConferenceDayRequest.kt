package com.ucsm.conecta.ucsmconecta.conferenceday.api.dto

import java.time.LocalDate

data class UpdateConferenceDayRequest(

    val date: LocalDate? = null,

    val isActive: Boolean? = null
)