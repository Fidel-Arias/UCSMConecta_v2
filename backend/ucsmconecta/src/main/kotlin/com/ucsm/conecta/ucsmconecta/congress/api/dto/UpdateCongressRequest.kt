package com.ucsm.conecta.ucsmconecta.congress.api.dto

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.Size
import java.time.LocalDate
import java.util.UUID

data class UpdateCongressRequest(

    @field:Size(
        min = 2,
        max = 50
    )
    val acronym: String? = null,

    @field:Size(
        min = 3,
        max = 200
    )
    val name: String? = null,

    val startDate: LocalDate? = null,

    val endDate: LocalDate? = null,

    @field:Min(0)
    @field:Max(1000)
    val minAttendanceRequired:
    Int? = null,

    @field:Min(0)
    @field:Max(100)
    val maxRefreshmentsAllowed:
    Int? = null,

    @field:Min(0)
    @field:Max(20)
    val dailyRefreshmentLimit:
    Int? = null,

    val professionalSchoolCode:
    UUID? = null,

    val isActive:
    Boolean? = null
)