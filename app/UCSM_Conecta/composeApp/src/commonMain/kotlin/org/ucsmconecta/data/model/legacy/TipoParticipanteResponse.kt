package org.ucsmconecta.data.model.legacy

import kotlinx.serialization.Serializable

@Serializable
data class TipoParticipanteResponse(
    val id: Long,
    val descripcion: String,
)