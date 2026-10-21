package com.ucsm.conecta.ucsmconecta.speaker.api.dto

import jakarta.validation.constraints.Size
import java.util.UUID

data class UpdateSpeakerRequest(

    @field:Size(min = 1, max = 100)
    val names: String? = null,

    @field:Size(min = 1, max = 100)
    val paternalSurname: String? = null,

    @field:Size(max = 100)
    val maternalSurname: String? = null,

    val academicDegreeCode: UUID? = null,

    val biography: String? = null,

    val isActive: Boolean? = null
)