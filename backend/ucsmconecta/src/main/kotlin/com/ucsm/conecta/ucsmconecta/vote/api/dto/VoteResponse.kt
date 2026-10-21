package com.ucsm.conecta.ucsmconecta.vote.api.dto

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

data class VoteResponse(

    val code: UUID,

    val score: Short,

    val createdAt: Instant,

    val updatedAt: Instant?,

    val attendance:
    AttendanceSummary

) {

    data class AttendanceSummary(
        val code: UUID,
        val attendedAt: Instant,
        val participant:
        ParticipantSummary,
        val presentation:
        PresentationSummary,
        val timeBlock:
        TimeBlockSummary
    )

    data class ParticipantSummary(
        val participantCongressCode: UUID,
        val participantCode: UUID,
        val fullName: String,
        val documentNumber: String
    )

    data class PresentationSummary(
        val sessionCode: UUID,
        val presentationCode: UUID,
        val title: String,
        val locationCode: UUID,
        val locationName: String
    )

    data class TimeBlockSummary(
        val code: UUID,
        val date: LocalDate,
        val startTime: LocalTime,
        val endTime: LocalTime
    )
}