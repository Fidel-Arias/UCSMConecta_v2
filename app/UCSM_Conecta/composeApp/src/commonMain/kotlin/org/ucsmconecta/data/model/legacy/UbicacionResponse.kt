package org.ucsmconecta.data.model.legacy

import kotlinx.serialization.Serializable

@Serializable
data class UbicacionResponse(
    val id: Long,
    val nombre: String
)
