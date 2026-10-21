package com.ucsm.conecta.ucsmconecta.collaborator.api.dto

data class DataRequestParticipante(
    val nombres: String,
    val apPaterno: String,
    val apMaterno: String,
    val numDocumento: String,
    val email: String,
    val tipoParticipanteId: Long,
    val password: String? = null
)

data class DataRequestAsistencia(
    val documentoParticipante: String,
    val bloqueId: Long,
    val ubicacionId: Long? = null,
    val ubicacionCod: String? = null,
    val congresoCod: String? = null
)

data class DataRequestRefrigerio(
    val documentoParticipante: String,
    val congresoCod: String? = null
)

data class DataResponseCollaborator(
    val success: String? = null,
    val error: String? = null
)

data class DataResponseAsistenciaRegistrada(
    val id: Long,
    val documentoNumber: String,
    val nombreCompleto: String,
    val horaAsistencia: String,
    val estado: String
)

data class DataResponseAforo(
    val bloqueId: Long,
    val ubicacionesNombre: String,
    val aforoActual: Int,
    val capacidadMaxima: Int,
    val aforoLleno: Boolean,
    val porcentajeOcupacion: Int,
    val asistencias: List<DataResponseAsistenciaRegistrada> = emptyList()
)


