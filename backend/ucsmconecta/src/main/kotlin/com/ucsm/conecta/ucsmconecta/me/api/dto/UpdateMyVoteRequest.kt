package com.ucsm.conecta.ucsmconecta.me.api.dto

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min

data class UpdateMyVoteRequest(

    @field:Min(1)
    @field:Max(5)
    val score: Short
)