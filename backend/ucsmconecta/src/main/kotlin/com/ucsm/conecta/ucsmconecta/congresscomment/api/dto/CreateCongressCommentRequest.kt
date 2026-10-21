package com.ucsm.conecta.ucsmconecta.congresscomment.api.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.util.UUID

data class CreateCongressCommentRequest(

    val participantCongressCode: UUID,

    val parentCommentCode: UUID? = null,

    @field:NotBlank
    @field:Size(max = 5000)
    val content: String
)