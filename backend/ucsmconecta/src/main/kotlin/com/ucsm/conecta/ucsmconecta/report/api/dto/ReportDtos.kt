package com.ucsm.conecta.ucsmconecta.report.api.dto

import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// 1. Reporte de Asistencia por Día (Conference Day)
data class DayAttendanceItemDto(
    val attendanceCode: UUID,
    val attendedAt: Instant,
    val status: String,
    val participantDocumentNumber: String,
    val participantFullName: String,
    val participantEmail: String?,
    val participantType: String,
    val professionalSchool: String,
    val presentationTitle: String,
    val locationName: String,
    val conferenceDayDate: LocalDate,
    val timeBlockFormatted: String
)

data class DaySummaryDto(
    val dayCode: UUID,
    val date: LocalDate,
    val totalAttendances: Long,
    val uniqueParticipants: Long
)

data class ConferenceDayReportResponse(
    val congressCode: UUID,
    val congressName: String,
    val daysSummary: List<DaySummaryDto>,
    val totalAttendances: Long,
    val totalUniqueParticipants: Long,
    val attendances: List<DayAttendanceItemDto>
)

// 2. Reporte de Asistencia por Sesión de Ponencia
data class SessionSummaryDto(
    val sessionCode: UUID,
    val presentationTitle: String,
    val locationName: String,
    val locationCapacity: Int?,
    val conferenceDayDate: LocalDate,
    val timeBlockFormatted: String,
    val registeredCount: Long,
    val attendedCount: Long,
    val attendanceRatePercent: Double
)

data class SessionAttendanceItemDto(
    val attendanceCode: UUID,
    val attendedAt: Instant,
    val status: String,
    val participantDocumentNumber: String,
    val participantFullName: String,
    val participantEmail: String?,
    val participantType: String,
    val professionalSchool: String,
    val sessionCode: UUID,
    val presentationTitle: String
)

data class PresentationSessionReportResponse(
    val congressCode: UUID,
    val congressName: String,
    val sessionsSummary: List<SessionSummaryDto>,
    val totalSessions: Int,
    val totalRegistered: Long,
    val totalAttended: Long,
    val attendances: List<SessionAttendanceItemDto>
)

// 3. Reporte de Refrigerios Registrados
data class RefreshmentItemDto(
    val refreshmentCode: UUID,
    val deliveredAt: Instant,
    val status: String,
    val participantDocumentNumber: String,
    val participantFullName: String,
    val participantEmail: String?,
    val participantType: String,
    val professionalSchool: String
)

data class RefreshmentReportResponse(
    val congressCode: UUID,
    val congressName: String,
    val totalDelivered: Long,
    val totalCancelled: Long,
    val uniqueBeneficiaries: Long,
    val refreshments: List<RefreshmentItemDto>
)
