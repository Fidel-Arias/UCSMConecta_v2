package com.ucsm.conecta.ucsmconecta.me.api.dto

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull
import java.util.UUID

data class CreateMyVoteRequest(

    @field:NotNull
    val attendanceCode: UUID,

    @field:Min(1)
    @field:Max(5)
    val score: Short
)