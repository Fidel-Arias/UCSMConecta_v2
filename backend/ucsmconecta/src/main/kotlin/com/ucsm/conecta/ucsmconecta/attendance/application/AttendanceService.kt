package com.ucsm.conecta.ucsmconecta.attendance.application

import com.ucsm.conecta.ucsmconecta.attendance.api.dto.AttendanceResponse
import com.ucsm.conecta.ucsmconecta.attendance.api.dto.CancelAttendanceRequest
import com.ucsm.conecta.ucsmconecta.attendance.api.dto.CreateAttendanceRequest
import com.ucsm.conecta.ucsmconecta.attendance.api.dto.DeleteAttendanceRequest
import com.ucsm.conecta.ucsmconecta.attendance.api.dto.DeletedAttendanceResponse
import com.ucsm.conecta.ucsmconecta.audit.application.AuditLogService
import com.ucsm.conecta.ucsmconecta.vote.infraestructure.persistence.VoteJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.util.ClientIp
import com.ucsm.conecta.ucsmconecta.shared.util.JsonText
import com.ucsm.conecta.ucsmconecta.attendance.domain.AttendanceCancellationSource
import com.ucsm.conecta.ucsmconecta.attendance.domain.AttendanceStatus
import com.ucsm.conecta.ucsmconecta.attendance.infraestructure.persistence.AttendanceJpaEntity
import com.ucsm.conecta.ucsmconecta.attendance.infraestructure.persistence.AttendanceJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationregistration.application.event.PresentationRegistrationChangedEvent
import com.ucsm.conecta.ucsmconecta.presentationregistration.domain.PresentationRegistrationStatus
import com.ucsm.conecta.ucsmconecta.presentationregistration.infraestructure.persistence.PresentationRegistrationJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import com.ucsm.conecta.ucsmconecta.shared.exception.BusinessRuleException
import com.ucsm.conecta.ucsmconecta.shared.exception.ConflictException
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.shared.security.authorization.AuthenticatedUserResolver
import com.ucsm.conecta.ucsmconecta.shared.util.UuidV7Generator
import org.springframework.context.ApplicationEventPublisher
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class AttendanceService(

    private val attendanceRepository:
    AttendanceJpaRepository,

    private val registrationRepository:
    PresentationRegistrationJpaRepository,

    private val userAccountRepository:
    UserAccountJpaRepository,

    private val authenticatedUserResolver:
    AuthenticatedUserResolver,

    private val uuidV7Generator:
    UuidV7Generator,

    private val applicationEventPublisher:
    ApplicationEventPublisher,
    private val voteRepository: VoteJpaRepository,
    private val auditLogService: AuditLogService
) {

    @Transactional
    fun register(
        congressCode: UUID,
        request: CreateAttendanceRequest,
        authentication: Authentication
    ): AttendanceResponse {

        val registration =
            registrationRepository
                .findByCodeAndCongressCodeForUpdate(
                    registrationCode =
                        request.presentationRegistrationCode,

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PRESENTATION_REGISTRATION_NOT_FOUND",

                    message =
                        "Inscripción a presentación no encontrada"
                )

        /*
         * Regla principal:
         * no se puede marcar asistencia sobre
         * una inscripción cancelada.
         */
        if (
            registration.status !=
            PresentationRegistrationStatus.ACTIVE
        ) {
            throw BusinessRuleException(
                errorCode =
                    "PRESENTATION_REGISTRATION_NOT_ACTIVE",

                message =
                    "No se puede registrar asistencia sobre una inscripción cancelada"
            )
        }

        val participantCongress =
            registration.participantCongress

        /*
         * No permitimos asistencia si la participación
         * al congreso ya está cancelada o suspendida.
         */
        when (
            participantCongress.status.name
        ) {

            "CANCELLED" -> {
                throw BusinessRuleException(
                    errorCode =
                        "PARTICIPANT_CONGRESS_CANCELLED",

                    message =
                        "La inscripción del participante al congreso está cancelada"
                )
            }

            "SUSPENDED" -> {
                throw BusinessRuleException(
                    errorCode =
                        "PARTICIPANT_CONGRESS_SUSPENDED",

                    message =
                        "La inscripción del participante al congreso está suspendida"
                )
            }
        }

        // Misma regla que en refrigerios: una cuenta inactiva no registra asistencia
        if (!participantCongress.participant.isActive) {
            throw BusinessRuleException(
                errorCode = "PARTICIPANT_INACTIVE",
                message = "El participante se encuentra inactivo"
            )
        }

        if (!participantCongress.participant.person.isActive) {
            throw BusinessRuleException(
                errorCode = "PERSON_INACTIVE",
                message = "La persona asociada se encuentra inactiva"
            )
        }

        val registrationId =
            requireNotNull(
                registration.id
            )

        if (
            attendanceRepository
                .existsByPresentationRegistrationId(
                    registrationId
                )
        ) {
            throw ConflictException(
                errorCode =
                    "ATTENDANCE_ALREADY_EXISTS",

                message =
                    "La inscripción ya tiene un registro de asistencia"
            )
        }

        val currentUserId =
            getCurrentInternalUserId(
                authentication
            )

        val attendance =
            AttendanceJpaEntity(
                code =
                    uuidV7Generator.generate(),

                presentationRegistration =
                    registration,

                status =
                    AttendanceStatus.PRESENT
            )

        attendance.registeredByUserId =
            currentUserId

        val savedAttendance =
            attendanceRepository.save(
                attendance
            )

        val session =
            registration.presentationSession

        val sessionCode =
            requireNotNull(
                session.code
            )

        val activeCount =
            registrationRepository
                .countActiveByPresentationSessionCode(sessionCode)
                .toInt()

        applicationEventPublisher.publishEvent(
            PresentationRegistrationChangedEvent(
                type = "ATTENDANCE_RECORDED",
                congressCode = congressCode,
                sessionCode = sessionCode,
                registeredCount = activeCount,
                capacity = session.location.capacity,
                registrationCode = registration.code,
                attendanceCode = savedAttendance.code,
                attendedAt = savedAttendance.attendedAt
            )
        )

        return toResponse(
            savedAttendance
        )
    }

    @Transactional
    fun cancel(
        congressCode: UUID,
        attendanceCode: UUID,
        request: CancelAttendanceRequest,
        authentication: Authentication
    ): AttendanceResponse {

        val attendance =
            attendanceRepository
                .findByCodeAndCongressCodeWithDetails(
                    attendanceCode =
                        attendanceCode,

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "ATTENDANCE_NOT_FOUND",

                    message =
                        "Registro de asistencia no encontrado"
                )

        if (
            attendance.status ==
            AttendanceStatus.CANCELLED
        ) {
            throw ConflictException(
                errorCode =
                    "ATTENDANCE_ALREADY_CANCELLED",

                message =
                    "La asistencia ya se encuentra cancelada"
            )
        }

        attendance.status =
            AttendanceStatus.CANCELLED

        attendance.cancelledAt =
            Instant.now()

        attendance.cancellationReason =
            normalizeOptionalText(
                request.reason
            )

        attendance.cancellationSource =
            AttendanceCancellationSource.USER

        attendance.cancelledByUserId =
            getCurrentInternalUserId(
                authentication
            )

        val saved =
            attendanceRepository.save(
                attendance
            )

        val registration =
            attendance.presentationRegistration

        val session =
            registration.presentationSession

        val sessionCode =
            requireNotNull(
                session.code
            )

        val activeCount =
            registrationRepository
                .countActiveByPresentationSessionCode(sessionCode)
                .toInt()

        applicationEventPublisher.publishEvent(
            PresentationRegistrationChangedEvent(
                type = "ATTENDANCE_CANCELLED",
                congressCode = congressCode,
                sessionCode = sessionCode,
                registeredCount = activeCount,
                capacity = session.location.capacity,
                registrationCode = registration.code,
                attendanceCode = saved.code,
                attendedAt = null
            )
        )

        return toResponse(
            saved
        )
    }

    @Transactional(readOnly = true)
    fun findByCode(
        congressCode: UUID,
        attendanceCode: UUID
    ): AttendanceResponse {

        val attendance =
            attendanceRepository
                .findByCodeAndCongressCodeWithDetails(
                    attendanceCode =
                        attendanceCode,

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "ATTENDANCE_NOT_FOUND",

                    message =
                        "Registro de asistencia no encontrado"
                )

        return toResponse(
            attendance
        )
    }

    @Transactional(readOnly = true)
    fun search(
        congressCode: UUID,
        status: AttendanceStatus?,
        page: Int,
        size: Int,
        q: String? = null,
        date: java.time.LocalDate? = null
    ): PageResponse<AttendanceResponse> {

        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "attendedAt"))

        // Sin comodines de LIKE: el texto se busca tal cual (DNI que empieza por, o parte del nombre)
        val text = q.orEmpty().trim().lowercase().replace(Regex("[%_\\\\]"), "")

        val result = attendanceRepository.searchForAdmin(
            congressCode = congressCode,
            status = status,
            from = date ?: java.time.LocalDate.of(1900, 1, 1),
            to = date ?: java.time.LocalDate.of(9999, 12, 31),
            q = text,
            pageable = pageable
        )

        val withVote = result.content.mapNotNull { it.id }
            .takeIf { it.isNotEmpty() }
            ?.let { voteRepository.findAttendanceIdsWithVote(it).toSet() }
            .orEmpty()

        return PageResponse(
            content = result.content.map { toResponse(it).copy(hasVote = it.id in withVote) },
            page = result.number,
            size = result.size,
            totalElements = result.totalElements,
            totalPages = result.totalPages,
            first = result.isFirst,
            last = result.isLast
        )
    }

    /**
     * Elimina DEFINITIVAMENTE una asistencia (y su voto, si lo tiene) y deja constancia en la auditoría, en la misma
     * transacción: si no se puede registrar la auditoría, la asistencia no se elimina.
     * La inscripción a la ponencia no se toca: la persona sigue inscrita, solo deja de constar que asistió.
     */
    @Transactional
    fun delete(
        congressCode: UUID,
        attendanceCode: UUID,
        request: DeleteAttendanceRequest,
        authentication: Authentication,
        client: ClientIp
    ): DeletedAttendanceResponse {

        val attendance = attendanceRepository.findByCodeAndCongressCodeWithDetails(
            attendanceCode = attendanceCode,
            congressCode = congressCode
        ) ?: throw ResourceNotFoundException(
            errorCode = "ATTENDANCE_NOT_FOUND",
            message = "Registro de asistencia no encontrado"
        )

        val userId = getCurrentInternalUserId(authentication)
        val attendanceId = requireNotNull(attendance.id)
        val vote = voteRepository.findByAttendanceId(attendanceId)

        val registration = attendance.presentationRegistration
        val session = registration.presentationSession
        val participantCongress = registration.participantCongress
        val person = participantCongress.participant.person
        val block = registration.timeBlock

        // Foto de lo que se elimina: después de borrarla ya no se podría reconstruir
        val before = JsonText.obj(
            "congressCode" to congressCode,
            "attendanceCode" to attendance.code,
            "status" to attendance.status.name,
            "attendedAt" to attendance.attendedAt,
            "cancelledAt" to attendance.cancelledAt,
            "cancellationReason" to attendance.cancellationReason,
            "registrationCode" to registration.code,
            "participant" to mapOf(
                "personCode" to person.code,
                "participantCode" to participantCongress.participant.code,
                "documentNumber" to person.documentNumber,
                "fullName" to listOfNotNull(person.names, person.paternalSurname, person.maternalSurname).joinToString(" ")
            ),
            "session" to mapOf(
                "sessionCode" to session.code,
                "presentation" to session.presentation.title,
                "location" to session.location.name,
                "date" to block.conferenceDay.date,
                "startTime" to block.startTime,
                "endTime" to block.endTime
            ),
            "vote" to vote?.let { mapOf("code" to it.code, "score" to it.score) }
        )
        val after = JsonText.obj(
            "reason" to request.reason.trim(),
            "deletedVote" to (vote != null),
            "ipSource" to client.source,
            "ipIsPublic" to client.isPublic,
            "forwardedFor" to client.forwardedFor
        )

        // El voto depende de la asistencia (FK RESTRICT): primero el voto, luego la asistencia
        if (vote != null) {
            voteRepository.delete(vote)
            voteRepository.flush()
        }
        attendanceRepository.delete(attendance)
        attendanceRepository.flush()

        val auditId = auditLogService.logEventReturningId(
            action = "ATTENDANCE_DELETED",
            entityType = "Attendance",
            entityId = attendanceId,
            oldValues = before,
            newValues = after,
            ipAddress = client.address,
            userAgent = client.userAgent,
            userId = userId
        )

        // Aforo en vivo: se avisa con el mismo tipo que usa "cancelar" para no romper a las apps ya publicadas
        val sessionCode = requireNotNull(session.code)
        applicationEventPublisher.publishEvent(
            PresentationRegistrationChangedEvent(
                type = "ATTENDANCE_CANCELLED",
                congressCode = congressCode,
                sessionCode = sessionCode,
                registeredCount = registrationRepository.countActiveByPresentationSessionCode(sessionCode).toInt(),
                capacity = session.location.capacity,
                registrationCode = registration.code,
                attendanceCode = attendance.code,
                attendedAt = null
            )
        )

        return DeletedAttendanceResponse(code = attendance.code, deletedVote = vote != null, auditId = auditId)
    }

    private fun normalizeOptionalText(
        value: String?
    ): String? {

        return value
            ?.trim()
            ?.replace(
                Regex("\\s+"),
                " "
            )
            ?.takeIf {
                it.isNotBlank()
            }
    }

    private fun getCurrentInternalUserId(
        authentication: Authentication
    ): Long {

        val userCode =
            authenticatedUserResolver
                .getUserCode(
                    authentication
                )

        val user =
            userAccountRepository
                .findByCode(
                    userCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "AUTHENTICATED_USER_NOT_FOUND",

                    message =
                        "Usuario autenticado no encontrado"
                )

        return requireNotNull(
            user.id
        )
    }

    private fun toResponse(
        attendance:
        AttendanceJpaEntity
    ): AttendanceResponse {

        val registration =
            attendance.presentationRegistration

        val participantCongress =
            registration.participantCongress

        val participant =
            participantCongress.participant

        val person =
            participant.person

        val session =
            registration.presentationSession

        val presentation =
            session.presentation

        val block =
            registration.timeBlock

        val day =
            block.conferenceDay

        val location =
            session.location

        val fullName =
            listOfNotNull(
                person.names,
                person.paternalSurname,
                person.maternalSurname
            )
                .joinToString(" ")

        return AttendanceResponse(
            code =
                attendance.code,

            status =
                attendance.status,

            attendedAt =
                attendance.attendedAt,

            cancelledAt =
                attendance.cancelledAt,

            cancellationReason =
                attendance.cancellationReason,

            cancellationSource =
                attendance.cancellationSource,

            registration =
                AttendanceResponse
                    .RegistrationSummary(

                        code =
                            registration.code,

                        participant =
                            AttendanceResponse
                                .ParticipantSummary(

                                    participantCongressCode =
                                        participantCongress.code,

                                    participantCode =
                                        participant.code,

                                    personCode =
                                        person.code,

                                    fullName =
                                        fullName,

                                    documentNumber =
                                        person.documentNumber
                                ),

                        session =
                            AttendanceResponse
                                .SessionSummary(

                                    code =
                                        session.code,

                                    presentation =
                                        AttendanceResponse
                                            .PresentationSummary(
                                                code =
                                                    presentation.code,

                                                title =
                                                    presentation.title
                                            ),

                                    timeBlock =
                                        AttendanceResponse
                                            .TimeBlockSummary(
                                                code =
                                                    block.code,

                                                conferenceDayCode =
                                                    day.code,

                                                date =
                                                    day.date,

                                                startTime =
                                                    block.startTime,

                                                endTime =
                                                    block.endTime
                                            ),

                                    location =
                                        AttendanceResponse
                                            .LocationSummary(
                                                code =
                                                    location.code,

                                                name =
                                                    location.name
                                            )
                                )
                    )
        )
    }
}