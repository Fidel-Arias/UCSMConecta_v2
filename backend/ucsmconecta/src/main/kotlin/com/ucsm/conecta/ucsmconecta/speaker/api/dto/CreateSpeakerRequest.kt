package com.ucsm.conecta.ucsmconecta.speaker.api.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.util.UUID

data class CreateSpeakerRequest(

    @field:NotBlank
    @field:Size(max = 100)
    val names: String,

    @field:NotBlank
    @field:Size(max = 100)
    val paternalSurname: String,

    @field:Size(max = 100)
    val maternalSurname: String? = null,

    val academicDegreeCode: UUID? = null,

    val biography: String? = null
)