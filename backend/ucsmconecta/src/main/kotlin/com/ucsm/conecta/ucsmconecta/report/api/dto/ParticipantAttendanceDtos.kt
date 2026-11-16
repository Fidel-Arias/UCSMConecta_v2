package com.ucsm.conecta.ucsmconecta.report.api.dto

import com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** Una fila por participante inscrito: su estado y el total de asistencias válidas (PRESENT). */
data class ParticipantAttendanceDto(
    val documentNumber: String,
    val fullName: String,
    val email: String?,
    val participantType: String,
    val professionalSchool: String,
    val status: ParticipantCongressStatus,
    val registrations: Long,
    val attended: Long,
    val cancelledAttendances: Long,
    val firstAttendanceAt: Instant?,
    val lastAttendanceAt: Instant?,
    /** Asistencias por día del congreso, en el mismo orden que [ParticipantAttendanceReportResponse.days]. */
    val attendedByDay: List<Long>
)

data class ParticipantAttendanceTotalDto(
    val participants: Int,
    val withAttendance: Int,
    val withoutAttendance: Int,
    val totalAttendances: Long,
    val participantsByStatus: Map<ParticipantCongressStatus, Long>
)

data class ParticipantAttendanceReportResponse(
    val congressCode: UUID,
    val congressName: String,
    val days: List<LocalDate>,
    val total: ParticipantAttendanceTotalDto,
    val participants: List<ParticipantAttendanceDto>
)
