package org.ucsmconecta.data.model.legacy

import kotlinx.serialization.Serializable
import org.ucsmconecta.data.model.legacy.DiaResponse
import org.ucsmconecta.data.model.legacy.PonenciaResponse
import org.ucsmconecta.data.model.legacy.UbicacionResponse

@Serializable
data class BloqueResponse(
    val id: Long,
    val horaInicial: String,
    val horaFinal: String,
    val dia: DiaResponse,
    val ubicacion: UbicacionResponse,
    val ponencia: PonenciaResponse
)
