package com.ucsm.conecta.ucsmconecta.speaker.api.dto

import java.time.Instant
import java.util.UUID

data class SpeakerResponse(

    val code: UUID,

    val names: String,

    val paternalSurname: String,

    val maternalSurname: String?,

    val fullName: String,

    val academicDegree:
    AcademicDegreeSummary?,

    val biography: String?,

    val isActive: Boolean,

    val createdAt: Instant,

    val updatedAt: Instant?

) {

    data class AcademicDegreeSummary(
        val code: UUID,
        val degreeKey: String,
        val description: String
    )
}