package com.ucsm.conecta.ucsmconecta.presentationspeaker.api.dto

import java.time.Instant
import java.util.UUID

data class PresentationSpeakerResponse(

    val speakerCode: UUID,

    val fullName: String,

    val academicDegree:
    AcademicDegreeSummary?,

    val createdAt: Instant

) {

    data class AcademicDegreeSummary(
        val code: UUID,
        val degreeKey: String,
        val description: String
    )
}