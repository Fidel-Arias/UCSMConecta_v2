package com.ucsm.conecta.ucsmconecta.participant.api.dto

import jakarta.validation.constraints.NotNull
import java.util.UUID

data class CreateParticipantRequest(

    @field:NotNull
    val personCode: UUID,

    @field:NotNull
    val participantTypeCode: UUID,

    @field:NotNull
    val professionalSchoolCode: UUID
)