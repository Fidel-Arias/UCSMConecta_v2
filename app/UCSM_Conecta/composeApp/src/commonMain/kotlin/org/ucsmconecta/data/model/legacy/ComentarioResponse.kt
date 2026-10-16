package org.ucsmconecta.data.model.legacy

import kotlinx.serialization.Serializable
import org.ucsmconecta.data.model.legacy.ParticipanteResponse

@Serializable
data class ComentarioResponse(
    val hora: String,
    val fecha: String,
    val participante: ParticipanteResponse,
    val texto: String
)
