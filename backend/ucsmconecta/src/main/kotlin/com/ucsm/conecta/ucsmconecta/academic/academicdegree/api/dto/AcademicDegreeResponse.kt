package com.ucsm.conecta.ucsmconecta.academic.academicdegree.api.dto

import java.time.Instant
import java.util.UUID

data class AcademicDegreeResponse(

    val code: UUID,

    val degreeKey: String,

    val description: String,

    val isActive: Boolean,

    val createdAt: Instant,

    val updatedAt: Instant?
)