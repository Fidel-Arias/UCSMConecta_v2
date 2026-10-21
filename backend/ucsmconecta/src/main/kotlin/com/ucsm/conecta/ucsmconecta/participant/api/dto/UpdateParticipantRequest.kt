package com.ucsm.conecta.ucsmconecta.participant.api.dto

import java.util.UUID

data class UpdateParticipantRequest(

    val names:
    String? = null,

    val paternalSurname:
    String? = null,

    val maternalSurname:
    String? = null,

    val documentNumber:
    String? = null,

    val email:
    String? = null,

    val password:
    String? = null,

    val participantTypeCode:
    UUID? = null,

    val professionalSchoolCode:
    UUID? = null,

    val isActive:
    Boolean? = null
)