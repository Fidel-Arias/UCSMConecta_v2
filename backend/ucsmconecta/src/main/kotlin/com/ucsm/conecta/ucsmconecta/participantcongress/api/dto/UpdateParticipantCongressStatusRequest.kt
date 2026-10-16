package com.ucsm.conecta.ucsmconecta.participantcongress.api.dto

import com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus
import jakarta.validation.constraints.NotNull

data class UpdateParticipantCongressStatusRequest(

    @field:NotNull
    val status:
    ParticipantCongressStatus
)