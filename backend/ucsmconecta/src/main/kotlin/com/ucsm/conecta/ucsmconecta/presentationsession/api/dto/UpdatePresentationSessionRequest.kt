package com.ucsm.conecta.ucsmconecta.presentationsession.api.dto

import java.util.UUID

data class UpdatePresentationSessionRequest(

    val presentationCode:
    UUID? = null,

    val timeBlockCode:
    UUID? = null,

    val locationCode:
    UUID? = null,

    val isActive:
    Boolean? = null
)