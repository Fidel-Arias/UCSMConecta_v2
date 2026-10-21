package com.ucsm.conecta.ucsmconecta.congress.api.dto

import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class CongressResponse(

    val code: UUID,

    val acronym: String,

    val name: String,

    val startDate: LocalDate,

    val endDate: LocalDate,

    val minAttendanceRequired: Int,

    val maxRefreshmentsAllowed: Int,

    val dailyRefreshmentLimit: Int,

    val isActive: Boolean,

    val professionalSchool:
    ProfessionalSchoolSummary,

    val createdAt: Instant,

    val updatedAt: Instant?
) {

    data class ProfessionalSchoolSummary(
        val code: UUID,
        val schoolKey: String,
        val name: String
    )
}