package com.ucsm.conecta.ucsmconecta.vote.api.dto

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min

data class UpdateVoteRequest(

    @field:Min(1)
    @field:Max(5)
    val score: Short
)