package com.ucsm.conecta.ucsmconecta.me.api.dto

import jakarta.validation.constraints.NotBlank

data class UpdateMyCongressCommentRequest(

    @field:NotBlank
    val content: String
)
