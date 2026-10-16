package org.ucsmconecta.data.model.legacy

import kotlinx.serialization.Serializable

@Serializable
data class CongresoResponse(
    val id: Long,
    val nombre: String,
    val codigo: String
)