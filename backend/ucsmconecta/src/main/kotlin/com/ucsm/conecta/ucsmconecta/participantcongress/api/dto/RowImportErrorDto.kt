package com.ucsm.conecta.ucsmconecta.participantcongress.api.dto

data class RowImportErrorDto(
    val rowNumber: Int,
    val documentNumber: String? = null,
    val errorCode: String,
    val message: String
)
