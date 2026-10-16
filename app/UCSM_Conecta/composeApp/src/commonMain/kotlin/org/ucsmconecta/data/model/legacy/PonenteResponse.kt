package org.ucsmconecta.data.model.legacy

import kotlinx.serialization.Serializable

@Serializable
data class PonenteResponse(
    val id: Long,
    val nombres: String,
    val apellidos: String
)