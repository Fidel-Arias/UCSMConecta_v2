package com.ucsm.conecta.ucsmconecta.report.application

import com.ucsm.conecta.ucsmconecta.attendance.domain.AttendanceStatus
import com.ucsm.conecta.ucsmconecta.attendance.infraestructure.persistence.AttendanceJpaRepository
import com.ucsm.conecta.ucsmconecta.conferenceday.infraestructure.persistence.ConferenceDayJpaRepository
import com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence.CongressJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationsession.infraestructure.persistence.PresentationSessionJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationregistration.infraestructure.persistence.PresentationRegistrationJpaRepository
import com.ucsm.conecta.ucsmconecta.refreshment.domain.RefreshmentStatus
import com.ucsm.conecta.ucsmconecta.refreshment.infraestructure.persistence.RefreshmentJpaRepository
import com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus
import com.ucsm.conecta.ucsmconecta.report.api.dto.*
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.vote.infraestructure.persistence.VoteJpaRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.format.DateTimeFormatter
import java.util.UUID

@Service
class ReportService(
    private val congressRepository: CongressJpaRepository,
    private val conferenceDayRepository: ConferenceDayJpaRepository,
    private val presentationSessionRepository: PresentationSessionJpaRepository,
    private val presentationRegistrationRepository: PresentationRegistrationJpaRepository,
    private val attendanceRepository: AttendanceJpaRepository,
    private val refreshmentRepository: RefreshmentJpaRepository,
    private val voteRepository: VoteJpaRepository,
    private val excelExportService: ExcelExportService
) {

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    @Transactional(readOnly = true)
    fun getConferenceDayReport(
        congressCode: UUID,
        dayCode: UUID?
    ): ConferenceDayReportResponse {
        val congress = congressRepository.findByCode(congressCode)
            ?: throw ResourceNotFoundException("CONGRESS_NOT_FOUND", "Congreso no encontrado")

        val allDays = conferenceDayRepository.findActiveByCongressCode(congressCode)
        val filteredDays = if (dayCode != null) {
            allDays.filter { it.code == dayCode }
        } else {
            allDays
        }

        val attendancesEntities = attendanceRepository.findAttendanceByCongressAndDayWithDetails(
            congressCode = congressCode,
            dayCode = dayCode
        )

        // Resumen por día
        val daysSummary = filteredDays.map { day ->
            val dayAtts = attendancesEntities.filter {
                it.presentationRegistration.timeBlock.conferenceDay.id == day.id
            }
            val presentAtts = dayAtts.filter { it.status == AttendanceStatus.PRESENT }
            val uniqueParts = presentAtts.map {
                it.presentationRegistration.participantCongress.participant.id
            }.distinct().size.toLong()

            DaySummaryDto(
                dayCode = day.code,
                date = day.date,
                totalAttendances = presentAtts.size.toLong(),
                uniqueParticipants = uniqueParts
            )
        }

        val totalPresent = attendancesEntities.count { it.status == AttendanceStatus.PRESENT }.toLong()
        val totalUnique = attendancesEntities.filter { it.status == AttendanceStatus.PRESENT }
            .map { it.presentationRegistration.participantCongress.participant.id }
            .distinct().size.toLong()

        val items = attendancesEntities.map { att ->
            val reg = att.presentationRegistration
            val part = reg.participantCongress.participant
            val person = part.person
            val tb = reg.timeBlock
            val cd = tb.conferenceDay

            DayAttendanceItemDto(
                attendanceCode = att.code,
                attendedAt = att.attendedAt,
                status = att.status.name,
                participantDocumentNumber = person.documentNumber,
                participantFullName = "${person.paternalSurname} ${person.maternalSurname ?: ""} ${person.names}".replace("\\s+".toRegex(), " ").trim(),
                participantEmail = person.email,
                participantType = part.participantType.description,
                professionalSchool = part.professionalSchool.name,
                presentationTitle = reg.presentationSession.presentation.title,
                locationName = reg.presentationSession.location.name,
                conferenceDayDate = cd.date,
                timeBlockFormatted = "${tb.startTime.format(timeFormatter)} - ${tb.endTime.format(timeFormatter)}"
            )
        }

        return ConferenceDayReportResponse(
            congressCode = congress.code,
            congressName = congress.name,
            daysSummary = daysSummary,
            totalAttendances = totalPresent,
            totalUniqueParticipants = totalUnique,
            attendances = items
        )
    }

    @Transactional(readOnly = true)
    fun exportConferenceDayReport(
        congressCode: UUID,
        dayCode: UUID?
    ): ByteArray {
        val report = getConferenceDayReport(congressCode, dayCode)
        return excelExportService.exportDayAttendance(report)
    }

    @Transactional(readOnly = true)
    fun getPresentationSessionReport(
        congressCode: UUID,
        sessionCode: UUID?
    ): PresentationSessionReportResponse {
        val congress = congressRepository.findByCode(congressCode)
            ?: throw ResourceNotFoundException("CONGRESS_NOT_FOUND", "Congreso no encontrado")

        val allSessions = presentationSessionRepository.findAllByCongressCodeWithDetails(congressCode)
        val filteredSessions = if (sessionCode != null) {
            allSessions.filter { it.code == sessionCode }
        } else {
            allSessions
        }

        val attendancesEntities = attendanceRepository.findAttendanceByCongressAndSessionWithDetails(
            congressCode = congressCode,
            sessionCode = sessionCode
        )

        val sessionsSummary = filteredSessions.map { s ->
            val regCount = presentationRegistrationRepository.countActiveByPresentationSessionId(s.id!!)
            val attCount = attendancesEntities.count {
                it.presentationRegistration.presentationSession.id == s.id && it.status == AttendanceStatus.PRESENT
            }.toLong()

            val rate = if (regCount > 0) (attCount.toDouble() / regCount.toDouble() * 100.0) else 0.0

            SessionSummaryDto(
                sessionCode = s.code,
                presentationTitle = s.presentation.title,
                locationName = s.location.name,
                locationCapacity = s.location.capacity,
                conferenceDayDate = s.timeBlock.conferenceDay.date,
                timeBlockFormatted = "${s.timeBlock.startTime.format(timeFormatter)} - ${s.timeBlock.endTime.format(timeFormatter)}",
                registeredCount = regCount,
                attendedCount = attCount,
                attendanceRatePercent = rate
            )
        }

        val totalReg = sessionsSummary.sumOf { it.registeredCount }
        val totalAtt = sessionsSummary.sumOf { it.attendedCount }

        val items = attendancesEntities.map { att ->
            val reg = att.presentationRegistration
            val part = reg.participantCongress.participant
            val person = part.person

            SessionAttendanceItemDto(
                attendanceCode = att.code,
                attendedAt = att.attendedAt,
                status = att.status.name,
                participantDocumentNumber = person.documentNumber,
                participantFullName = "${person.paternalSurname} ${person.maternalSurname ?: ""} ${person.names}".replace("\\s+".toRegex(), " ").trim(),
                participantEmail = person.email,
                participantType = part.participantType.description,
                professionalSchool = part.professionalSchool.name,
                sessionCode = reg.presentationSession.code,
                presentationTitle = reg.presentationSession.presentation.title
            )
        }

        return PresentationSessionReportResponse(
            congressCode = congress.code,
            congressName = congress.name,
            sessionsSummary = sessionsSummary,
            totalSessions = sessionsSummary.size,
            totalRegistered = totalReg,
            totalAttended = totalAtt,
            attendances = items
        )
    }

    @Transactional(readOnly = true)
    fun exportPresentationSessionReport(
        congressCode: UUID,
        sessionCode: UUID?
    ): ByteArray {
        val report = getPresentationSessionReport(congressCode, sessionCode)
        return excelExportService.exportSessionAttendance(report)
    }

    @Transactional(readOnly = true)
    fun getRefreshmentReport(
        congressCode: UUID,
        status: RefreshmentStatus?
    ): RefreshmentReportResponse {
        val congress = congressRepository.findByCode(congressCode)
            ?: throw ResourceNotFoundException("CONGRESS_NOT_FOUND", "Congreso no encontrado")

        val refreshments = refreshmentRepository.findRefreshmentsByCongressWithDetails(
            congressCode = congressCode,
            status = status
        )

        val totalDelivered = refreshments.count { it.status == RefreshmentStatus.DELIVERED }.toLong()
        val totalCancelled = refreshments.count { it.status == RefreshmentStatus.CANCELLED }.toLong()
        val uniqueBeneficiaries = refreshments.filter { it.status == RefreshmentStatus.DELIVERED }
            .map { it.participantCongress.participant.id }
            .distinct().size.toLong()

        val items = refreshments.map { ref ->
            val part = ref.participantCongress.participant
            val person = part.person

            RefreshmentItemDto(
                refreshmentCode = ref.code,
                deliveredAt = ref.deliveredAt,
                status = ref.status.name,
                participantDocumentNumber = person.documentNumber,
                participantFullName = "${person.paternalSurname} ${person.maternalSurname ?: ""} ${person.names}".replace("\\s+".toRegex(), " ").trim(),
                participantEmail = person.email,
                participantType = part.participantType.description,
                professionalSchool = part.professionalSchool.name
            )
        }

        return RefreshmentReportResponse(
            congressCode = congress.code,
            congressName = congress.name,
            totalDelivered = totalDelivered,
            totalCancelled = totalCancelled,
            uniqueBeneficiaries = uniqueBeneficiaries,
            refreshments = items
        )
    }

    @Transactional(readOnly = true)
    fun exportRefreshmentReport(
        congressCode: UUID,
        status: RefreshmentStatus?
    ): ByteArray {
        val report = getRefreshmentReport(congressCode, status)
        return excelExportService.exportRefreshments(report)
    }

    // 4. Reporte de Votaciones por Ponencia
    @Transactional(readOnly = true)
    fun getVotesReport(congressCode: UUID): VotesReportResponse {
        val congress = congressRepository.findByCode(congressCode)
            ?: throw ResourceNotFoundException("CONGRESS_NOT_FOUND", "Congreso no encontrado")

        val sessions = presentationSessionRepository.findAllByCongressCodeWithDetails(congressCode)

        // Dos consultas agrupadas (no se cargan los votos ni las asistencias una por una)
        val votesBySession: Map<Long, Map<Int, Long>> = voteRepository
            .countBySessionAndScore(congressCode, AttendanceStatus.PRESENT)
            .groupBy { it.sessionId }
            .mapValues { (_, rows) -> rows.associate { it.score.toInt() to it.votes } }
        val attendedBySession: Map<Long, Long> = attendanceRepository
            .countBySession(congressCode, AttendanceStatus.PRESENT)
            .associate { it.sessionId to it.total }

        val rows = sessions.map { s ->
            val counts = votesBySession[s.id!!].orEmpty()
            SessionVotesDto(
                sessionCode = s.code,
                presentationTitle = s.presentation.title,
                locationName = s.location.name,
                conferenceDayDate = s.timeBlock.conferenceDay.date,
                timeBlockFormatted = "${s.timeBlock.startTime.format(timeFormatter)} - ${s.timeBlock.endTime.format(timeFormatter)}",
                attendedCount = attendedBySession[s.id!!] ?: 0L,
                votesCount = counts.values.sum(),
                averageScore = average(counts),
                participationRatePercent = rate(counts.values.sum(), attendedBySession[s.id!!] ?: 0L),
                distribution = distribution(counts)
            )
        }

        val totalCounts = (1..5).associateWith { score -> rows.sumOf { distributionOf(it.distribution, score) } }
        val totalVotes = totalCounts.values.sum()
        val totalAttended = rows.sumOf { it.attendedCount }

        return VotesReportResponse(
            congressCode = congress.code,
            congressName = congress.name,
            total = VotesTotalDto(
                totalSessions = rows.size,
                sessionsWithVotes = rows.count { it.votesCount > 0 },
                attendedCount = totalAttended,
                votesCount = totalVotes,
                averageScore = average(totalCounts),
                participationRatePercent = rate(totalVotes, totalAttended),
                distribution = distribution(totalCounts)
            ),
            sessions = rows
        )
    }

    @Transactional(readOnly = true)
    fun exportVotesReport(congressCode: UUID): ByteArray =
        excelExportService.exportVotes(getVotesReport(congressCode))

    // 5. Asistencias por participante (estado + total de asistencias)
    @Transactional(readOnly = true)
    fun getParticipantAttendanceReport(congressCode: UUID, status: ParticipantCongressStatus?): ParticipantAttendanceReportResponse {
        val congress = congressRepository.findByCode(congressCode)
            ?: throw ResourceNotFoundException("CONGRESS_NOT_FOUND", "Congreso no encontrado")

        val days = conferenceDayRepository.findActiveByCongressCode(congressCode).map { it.date }.distinct().sorted()
        val byDay: Map<Long, Map<java.time.LocalDate, Long>> = attendanceRepository
            .countByParticipantAndDay(congressCode, AttendanceStatus.PRESENT)
            .groupBy { it.pcId }
            .mapValues { (_, rows) -> rows.associate { it.day to it.total } }

        val rows = attendanceRepository.summarizeByParticipant(
            congressCode,
            status?.let { listOf(it) } ?: ParticipantCongressStatus.entries,
            AttendanceStatus.PRESENT,
            AttendanceStatus.CANCELLED
        ).map {
            ParticipantAttendanceDto(
                documentNumber = it.documentNumber,
                fullName = listOfNotNull(it.names, it.paternalSurname, it.maternalSurname).joinToString(" "),
                email = it.email,
                participantType = it.participantType,
                professionalSchool = it.professionalSchool,
                status = it.status,
                registrations = it.registrations,
                attended = it.attended,
                cancelledAttendances = it.cancelled,
                firstAttendanceAt = it.firstAt,
                lastAttendanceAt = it.lastAt,
                attendedByDay = days.map { d -> byDay[it.pcId]?.get(d) ?: 0L }
            )
        }

        return ParticipantAttendanceReportResponse(
            congressCode = congress.code,
            congressName = congress.name,
            days = days,
            total = ParticipantAttendanceTotalDto(
                participants = rows.size,
                withAttendance = rows.count { it.attended > 0 },
                withoutAttendance = rows.count { it.attended == 0L },
                totalAttendances = rows.sumOf { it.attended },
                participantsByStatus = rows.groupingBy { it.status }.eachCount().mapValues { it.value.toLong() }
            ),
            participants = rows
        )
    }

    @Transactional(readOnly = true)
    fun exportParticipantAttendanceReport(congressCode: UUID, status: ParticipantCongressStatus?): ByteArray =
        excelExportService.exportParticipantAttendance(getParticipantAttendanceReport(congressCode, status))

    private fun distribution(counts: Map<Int, Long>) = VoteDistributionDto(
        score1 = counts[1] ?: 0L, score2 = counts[2] ?: 0L, score3 = counts[3] ?: 0L, score4 = counts[4] ?: 0L, score5 = counts[5] ?: 0L
    )

    private fun distributionOf(d: VoteDistributionDto, score: Int): Long = when (score) {
        1 -> d.score1; 2 -> d.score2; 3 -> d.score3; 4 -> d.score4; else -> d.score5
    }

    /** Promedio de 1 a 5 con dos decimales; null si no hay votos. */
    private fun average(counts: Map<Int, Long>): Double? {
        val votes = counts.values.sum()
        if (votes == 0L) return null
        return Math.round(counts.entries.sumOf { (score, n) -> score * n }.toDouble() / votes * 100) / 100.0
    }

    /** % de asistentes que votaron, con un decimal. */
    private fun rate(votes: Long, attended: Long): Double =
        if (attended > 0) Math.round(votes.toDouble() / attended * 1000) / 10.0 else 0.0
}
