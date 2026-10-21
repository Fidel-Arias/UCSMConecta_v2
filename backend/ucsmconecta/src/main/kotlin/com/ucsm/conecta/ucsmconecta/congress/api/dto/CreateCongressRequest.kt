package com.ucsm.conecta.ucsmconecta.congress.api.dto

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.time.LocalDate
import java.util.UUID

data class CreateCongressRequest(

    @field:NotBlank
    @field:Size(
        min = 2,
        max = 50
    )
    val acronym: String,

    @field:NotBlank
    @field:Size(
        min = 3,
        max = 200
    )
    val name: String,

    @field:NotNull
    val startDate: LocalDate,

    @field:NotNull
    val endDate: LocalDate,

    @field:Min(0)
    @field:Max(1000)
    val minAttendanceRequired: Int,

    @field:Min(0)
    @field:Max(100)
    val maxRefreshmentsAllowed: Int,

    @field:Min(0)
    @field:Max(20)
    val dailyRefreshmentLimit: Int,

    @field:NotNull
    val professionalSchoolCode: UUID
)