package com.ucsm.conecta.ucsmconecta.me.api.dto

import jakarta.validation.constraints.NotBlank
import java.util.UUID

data class CreateMyCongressCommentRequest(

    @field:NotBlank
    val content: String,

    val parentCommentCode: UUID? = null
)
