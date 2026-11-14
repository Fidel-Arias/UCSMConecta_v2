package com.ucsm.conecta.ucsmconecta.report.api.dto

import java.time.LocalDate
import java.util.UUID

/** Cuántos votos recibió cada puntuación (de 1 a 5). */
data class VoteDistributionDto(
    val score1: Long,
    val score2: Long,
    val score3: Long,
    val score4: Long,
    val score5: Long
)

/** Votos de una sesión de ponencia. [averageScore] es null si nadie votó. */
data class SessionVotesDto(
    val sessionCode: UUID,
    val presentationTitle: String,
    val locationName: String,
    val conferenceDayDate: LocalDate,
    val timeBlockFormatted: String,
    val attendedCount: Long,
    val votesCount: Long,
    val averageScore: Double?,
    val participationRatePercent: Double,
    val distribution: VoteDistributionDto
)

/** Total de todas las ponencias del congreso. */
data class VotesTotalDto(
    val totalSessions: Int,
    val sessionsWithVotes: Int,
    val attendedCount: Long,
    val votesCount: Long,
    val averageScore: Double?,
    val participationRatePercent: Double,
    val distribution: VoteDistributionDto
)

data class VotesReportResponse(
    val congressCode: UUID,
    val congressName: String,
    val total: VotesTotalDto,
    val sessions: List<SessionVotesDto>
)
