package com.ucsm.conecta.ucsmconecta.me.api.dto

import com.ucsm.conecta.ucsmconecta.presentationregistration.domain.PresentationRegistrationStatus
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

data class MeScheduleResponse(

    val congress: CongressSummary,

    val days: List<DaySummary>

) {

    data class CongressSummary(
        val code: UUID,
        val acronym: String,
        val name: String
    )

    data class DaySummary(
        val code: UUID,
        val date: LocalDate,
        val blocks: List<TimeBlockSummary>
    )

    data class TimeBlockSummary(
        val id: Long? = null,
        val code: UUID,
        val startTime: LocalTime,
        val endTime: LocalTime,
        val sessions: List<SessionSummary>
    )

    data class SessionSummary(
        val code: UUID,

        val presentation: PresentationSummary,

        val location: LocationSummary,

        val speakers: List<SpeakerSummary>,

        val myRegistration: MyRegistrationSummary?,

        val registeredCount: Int = 0
    )

    data class PresentationSummary(
        val code: UUID,
        val title: String,
        val description: String?
    )

    data class LocationSummary(
        val code: UUID,
        val name: String,
        val description: String?,
        val capacity: Int?
    )

    data class SpeakerSummary(
        val code: UUID,
        val fullName: String,
        val academicDegree: String?
    )

    data class MyRegistrationSummary(
        val code: UUID,
        val status: PresentationRegistrationStatus
    )
}