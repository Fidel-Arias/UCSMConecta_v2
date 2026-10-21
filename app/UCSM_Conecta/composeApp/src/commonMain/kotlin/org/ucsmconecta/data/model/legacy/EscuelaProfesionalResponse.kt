package org.ucsmconecta.data.model.legacy

import kotlinx.serialization.Serializable

@Serializable
data class EscuelaProfesionalResponse(
    val id: Int,
    val nombre: String,
    val codigo: String
)