package org.ucsmconecta.data.errors

import kotlinx.serialization.Serializable

@Serializable
data class ErrorResponse(
    val status: Int? = null,
    val error: String? = null,
    val code: String? = null,
    val message: String? = null,
    val path: String? = null
)
