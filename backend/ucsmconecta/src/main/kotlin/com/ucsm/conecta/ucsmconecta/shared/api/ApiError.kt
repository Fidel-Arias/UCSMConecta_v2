package com.ucsm.conecta.ucsmconecta.shared.api

import com.fasterxml.jackson.annotation.JsonInclude
import java.time.Instant

@JsonInclude(JsonInclude.Include.NON_NULL)
data class ApiError(

    val timestamp: Instant =
        Instant.now(),

    val status: Int,

    val error: String,

    val code: String,

    val message: String,

    val path: String,

    val validationErrors:
    Map<String, String>? = null
)