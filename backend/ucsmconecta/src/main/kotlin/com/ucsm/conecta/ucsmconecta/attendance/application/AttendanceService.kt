package com.ucsm.conecta.ucsmconecta.attendance.application

import com.ucsm.conecta.ucsmconecta.attendance.api.dto.AttendanceResponse
import com.ucsm.conecta.ucsmconecta.attendance.api.dto.CancelAttendanceRequest
import com.ucsm.conecta.ucsmconecta.attendance.api.dto.CreateAttendanceRequest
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
    ApplicationEventPublisher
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
        size: Int
    ): PageResponse<AttendanceResponse> {

        val pageable =
            PageRequest.of(
                page,
                size,
                Sort.by(
                    Sort.Direction.DESC,
                    "attendedAt"
                )
            )

        val result =
            attendanceRepository
                .findByCongress(
                    congressCode =
                        congressCode,

                    status =
                        status,

                    pageable =
                        pageable
                )

        return PageResponse(
            content =
                result.content.map {
                    toResponse(it)
                },

            page =
                result.number,

            size =
                result.size,

            totalElements =
                result.totalElements,

            totalPages =
                result.totalPages,

            first =
                result.isFirst,

            last =
                result.isLast
        )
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