package com.ucsm.conecta.ucsmconecta.congresscomment.api.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class UpdateCongressCommentRequest(

    @field:NotBlank
    @field:Size(max = 5000)
    val content: String
)