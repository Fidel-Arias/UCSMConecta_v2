package com.ucsm.conecta.ucsmconecta.presentationspeaker.api.dto

import jakarta.validation.constraints.NotNull
import java.util.UUID

data class AssignSpeakerRequest(

    @field:NotNull
    val speakerCode: UUID
)