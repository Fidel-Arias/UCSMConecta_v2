package org.ucsmconecta.mod.data.model.asistencia

import kotlinx.serialization.Serializable

@Serializable
data class DataRequestAsistencia(
    val documentoParticipante: String,
    val bloqueId: Long,
    val ubicacionId: Long? = null,
    val ubicacionCod: String? = null,
    val congresoCod: String
)

@Serializable
data class DataResponseAsistencia(
    val success: String? = null,
    val error: String? = null
)

@Serializable
data class DataResponseAsistenciaRegistrada(
    val id: Long,
    val documentoNumber: String,
    val nombreCompleto: String,
    val horaAsistencia: String,
    val estado: String
)

@Serializable
data class DataResponseAforo(
    val bloqueId: Long,
    val ubicacionesNombre: String,
    val aforoActual: Int,
    val capacidadMaxima: Int,
    val aforoLleno: Boolean,
    val porcentajeOcupacion: Int,
    val asistencias: List<DataResponseAsistenciaRegistrada> = emptyList()
)