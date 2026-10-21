package com.ucsm.conecta.ucsmconecta.report.application

import com.ucsm.conecta.ucsmconecta.attendance.domain.AttendanceStatus
import com.ucsm.conecta.ucsmconecta.attendance.infraestructure.persistence.AttendanceJpaRepository
import com.ucsm.conecta.ucsmconecta.conferenceday.infraestructure.persistence.ConferenceDayJpaRepository
import com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence.CongressJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationsession.infraestructure.persistence.PresentationSessionJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationregistration.infraestructure.persistence.PresentationRegistrationJpaRepository
import com.ucsm.conecta.ucsmconecta.refreshment.domain.RefreshmentStatus
import com.ucsm.conecta.ucsmconecta.refreshment.infraestructure.persistence.RefreshmentJpaRepository
import com.ucsm.conecta.ucsmconecta.report.api.dto.*
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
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
}
