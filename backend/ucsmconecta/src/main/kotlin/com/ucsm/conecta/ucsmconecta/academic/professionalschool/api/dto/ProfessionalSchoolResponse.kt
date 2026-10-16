package com.ucsm.conecta.ucsmconecta.academic.professionalschool.api.dto

import java.time.Instant
import java.util.UUID

data class ProfessionalSchoolResponse(
    val code: UUID,
    val schoolKey: String,
    val name: String,
    val isActive: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant?
)