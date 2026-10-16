package org.ucsmconecta.data.model.legacy

import kotlinx.serialization.Serializable
import org.ucsmconecta.data.model.legacy.PonenteResponse

@Serializable
data class PonenciaResponse(
    val id: Long,
    val nombre: String,
    val ponente: PonenteResponse,
)
