package com.ucsm.conecta.ucsmconecta.presentationregistration.application

import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaEntity
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationregistration.api.dto.CancelPresentationRegistrationRequest
import com.ucsm.conecta.ucsmconecta.presentationregistration.api.dto.CreatePresentationRegistrationRequest
import com.ucsm.conecta.ucsmconecta.presentationregistration.api.dto.PresentationRegistrationResponse
import com.ucsm.conecta.ucsmconecta.presentationregistration.api.dto.SwitchPresentationRegistrationRequest
import com.ucsm.conecta.ucsmconecta.presentationregistration.domain.CancellationSource
import com.ucsm.conecta.ucsmconecta.presentationregistration.domain.PresentationRegistrationStatus
import com.ucsm.conecta.ucsmconecta.presentationregistration.infraestructure.persistence.PresentationRegistrationJpaEntity
import com.ucsm.conecta.ucsmconecta.presentationregistration.infraestructure.persistence.PresentationRegistrationJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationsession.infraestructure.persistence.PresentationSessionJpaEntity
import com.ucsm.conecta.ucsmconecta.presentationsession.infraestructure.persistence.PresentationSessionJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import com.ucsm.conecta.ucsmconecta.shared.exception.BusinessRuleException
import com.ucsm.conecta.ucsmconecta.shared.exception.ConflictException
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.shared.security.authorization.AuthenticatedUserResolver
import com.ucsm.conecta.ucsmconecta.shared.util.UuidV7Generator
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

import com.ucsm.conecta.ucsmconecta.attendance.infraestructure.persistence.AttendanceJpaRepository
import com.ucsm.conecta.ucsmconecta.attendance.domain.AttendanceStatus
import com.ucsm.conecta.ucsmconecta.presentationregistration.api.dto.SessionParticipantRegistrationResponse
import com.ucsm.conecta.ucsmconecta.presentationregistration.application.event.PresentationRegistrationChangedEvent
import org.springframework.context.ApplicationEventPublisher

@Service
class PresentationRegistrationService(

    private val registrationRepository:
    PresentationRegistrationJpaRepository,

    private val participantCongressRepository:
    ParticipantCongressJpaRepository,

    private val sessionRepository:
    PresentationSessionJpaRepository,

    private val attendanceRepository:
    AttendanceJpaRepository,

    private val userAccountRepository:
    UserAccountJpaRepository,

    private val authenticatedUserResolver:
    AuthenticatedUserResolver,

    private val uuidV7Generator:
    UuidV7Generator,

    private val eventPublisher:
    ApplicationEventPublisher
) {

    @Transactional
    fun register(
        congressCode: UUID,
        participantCongressCode: UUID,
        request: CreatePresentationRegistrationRequest,
        authentication: Authentication
    ): PresentationRegistrationResponse {

        val participantCongress =
            findParticipantCongressForUpdate(
                congressCode,
                participantCongressCode
            )

        validateParticipantCongress(
            participantCongress
        )

        val session =
            findValidSession(
                congressCode,
                request.presentationSessionCode
            )

        val capacity = session.location.capacity
        val sessionId = requireNotNull(session.id)
        if (capacity != null && capacity > 0) {
            val currentActiveCount = registrationRepository.countActiveByPresentationSessionId(sessionId)
            if (currentActiveCount >= capacity) {
                throw BusinessRuleException(
                    errorCode = "LOCATION_CAPACITY_FULL",
                    message = "${session.location.name} ha llegado a su capacidad máxima"
                )
            }
        }

        val participantCongressId =
            requireNotNull(
                participantCongress.id
            )

        val timeBlockId =
            requireNotNull(
                session.timeBlock.id
            )

        val existing =
            registrationRepository
                .findByParticipantCongressIdAndTimeBlockIdAndStatus(
                    participantCongressId,
                    timeBlockId,
                    PresentationRegistrationStatus.ACTIVE
                )

        if (existing != null) {
            throw ConflictException(
                errorCode =
                    "ACTIVE_PRESENTATION_REGISTRATION_ALREADY_EXISTS",

                message =
                    "El participante ya tiene una presentación seleccionada en este bloque horario"
            )
        }

        val registration =
            PresentationRegistrationJpaEntity(
                code =
                    uuidV7Generator.generate(),

                participantCongress =
                    participantCongress,

                presentationSession =
                    session,

                timeBlock =
                    session.timeBlock,

                status =
                    PresentationRegistrationStatus.ACTIVE
            )

        val saved = registrationRepository.saveAndFlush(registration)

        val updatedCount = registrationRepository.countActiveByPresentationSessionId(sessionId).toInt()
        eventPublisher.publishEvent(
            PresentationRegistrationChangedEvent(
                type = "REGISTRATION_CHANGED",
                congressCode = congressCode,
                sessionCode = session.code,
                registeredCount = updatedCount,
                capacity = session.location.capacity,
                registrationCode = saved.code
            )
        )

        return toResponse(saved)
    }

    @Transactional
    fun cancel(
        congressCode: UUID,
        participantCongressCode: UUID,
        registrationCode: UUID,
        request: CancelPresentationRegistrationRequest,
        authentication: Authentication
    ): PresentationRegistrationResponse {

        /*
         * Bloqueamos al participante para evitar:
         * cancelación + nueva selección concurrente.
         */
        findParticipantCongressForUpdate(
            congressCode,
            participantCongressCode
        )

        val registration =
            findRegistration(
                congressCode,
                participantCongressCode,
                registrationCode
            )

        if (
            registration.status ==
            PresentationRegistrationStatus.CANCELLED
        ) {
            throw ConflictException(
                errorCode =
                    "PRESENTATION_REGISTRATION_ALREADY_CANCELLED",

                message =
                    "La inscripción ya se encuentra cancelada"
            )
        }

        val regId = requireNotNull(registration.id)
        if (attendanceRepository.existsByPresentationRegistrationId(regId)) {
            throw BusinessRuleException(
                errorCode =
                    "ATTENDANCE_ALREADY_REGISTERED",

                message =
                    "No se puede cancelar la inscripción porque la asistencia ya fue registrada"
            )
        }

        cancelRegistration(
            registration =
                registration,

            reason =
                normalizeOptionalText(
                    request.reason
                ),

            cancellationSource =
                CancellationSource.USER,

            cancelledByUserId =
                getCurrentInternalUserId(
                    authentication
                )
        )

        val saved = registrationRepository.saveAndFlush(registration)

        val sessionId = requireNotNull(registration.presentationSession.id)
        val updatedCount = registrationRepository.countActiveByPresentationSessionId(sessionId).toInt()
        eventPublisher.publishEvent(
            PresentationRegistrationChangedEvent(
                type = "REGISTRATION_CHANGED",
                congressCode = congressCode,
                sessionCode = registration.presentationSession.code,
                registeredCount = updatedCount,
                capacity = registration.presentationSession.location.capacity,
                registrationCode = saved.code
            )
        )

        return toResponse(saved)
    }

    @Transactional
    fun switchPresentation(
        congressCode: UUID,
        participantCongressCode: UUID,
        registrationCode: UUID,
        request: SwitchPresentationRegistrationRequest,
        authentication: Authentication
    ): PresentationRegistrationResponse {

        val participantCongress =
            findParticipantCongressForUpdate(
                congressCode,
                participantCongressCode
            )

        validateParticipantCongress(
            participantCongress
        )

        val currentRegistration =
            findRegistration(
                congressCode,
                participantCongressCode,
                registrationCode
            )

        if (
            currentRegistration.status !=
            PresentationRegistrationStatus.ACTIVE
        ) {
            throw BusinessRuleException(
                errorCode =
                    "PRESENTATION_REGISTRATION_NOT_ACTIVE",

                message =
                    "Solo se puede cambiar una inscripción activa"
            )
        }

        val newSession =
            findValidSession(
                congressCode,
                request.presentationSessionCode
            )

        val newCapacity = newSession.location.capacity
        val newSessionId = requireNotNull(newSession.id)
        if (newCapacity != null && newCapacity > 0) {
            val currentActiveCount = registrationRepository.countActiveByPresentationSessionId(newSessionId)
            if (currentActiveCount >= newCapacity) {
                throw BusinessRuleException(
                    errorCode = "LOCATION_CAPACITY_FULL",
                    message = "${newSession.location.name} ha llegado a su capacidad máxima"
                )
            }
        }

        /*
         * La funcionalidad solicitada es cambiar de
         * presentación DENTRO DEL MISMO BLOQUE.
         */
        if (
            requireNotNull(
                currentRegistration.timeBlock.id
            )
            !=
            requireNotNull(
                newSession.timeBlock.id
            )
        ) {
            throw BusinessRuleException(
                errorCode =
                    "PRESENTATION_SWITCH_DIFFERENT_TIME_BLOCK",

                message =
                    "El cambio de presentación debe realizarse dentro del mismo bloque horario"
            )
        }

        if (
            currentRegistration
                .presentationSession
                .code ==
            newSession.code
        ) {
            throw ConflictException(
                errorCode =
                    "SAME_PRESENTATION_SESSION",

                message =
                    "La nueva sesión es la misma que ya tiene seleccionada"
            )
        }

        val currentUserId =
            getCurrentInternalUserId(
                authentication
            )

        val oldSessionCode = currentRegistration.presentationSession.code
        val oldSessionId = requireNotNull(currentRegistration.presentationSession.id)
        val oldSessionCapacity = currentRegistration.presentationSession.location.capacity

        /*
         * 1. Preservamos el historial cancelando.
         */
        cancelRegistration(
            registration =
                currentRegistration,

            reason =
                normalizeOptionalText(
                    request.reason
                )
                    ?: "Cambio de presentación",

            cancellationSource =
                CancellationSource.USER,

            cancelledByUserId =
                currentUserId
        )

        /*
         * Importante:
         *
         * hacemos flush para que PostgreSQL vea el registro
         * anterior como CANCELLED antes del INSERT nuevo.
         *
         * De esta manera el índice parcial:
         *
         * UNIQUE(participant_congress_id, time_block_id)
         * WHERE status='ACTIVE'
         *
         * ya no considera al registro anterior.
         */
        registrationRepository
            .saveAndFlush(
                currentRegistration
            )

        val oldSessionUpdatedCount = registrationRepository.countActiveByPresentationSessionId(oldSessionId).toInt()
        eventPublisher.publishEvent(
            PresentationRegistrationChangedEvent(
                type = "REGISTRATION_CHANGED",
                congressCode = congressCode,
                sessionCode = oldSessionCode,
                registeredCount = oldSessionUpdatedCount,
                capacity = oldSessionCapacity
            )
        )

        val newRegistration =
            PresentationRegistrationJpaEntity(
                code =
                    uuidV7Generator.generate(),

                participantCongress =
                    participantCongress,

                presentationSession =
                    newSession,

                timeBlock =
                    newSession.timeBlock,

                status =
                    PresentationRegistrationStatus.ACTIVE
            )

        val savedNew = registrationRepository.save(newRegistration)

        val newSessionUpdatedCount = registrationRepository.countActiveByPresentationSessionId(newSessionId).toInt()
        eventPublisher.publishEvent(
            PresentationRegistrationChangedEvent(
                type = "REGISTRATION_CHANGED",
                congressCode = congressCode,
                sessionCode = newSession.code,
                registeredCount = newSessionUpdatedCount,
                capacity = newCapacity
            )
        )

        return toResponse(savedNew)
    }

    @Transactional(readOnly = true)
    fun findByCode(
        congressCode: UUID,
        participantCongressCode: UUID,
        registrationCode: UUID
    ): PresentationRegistrationResponse {

        return toResponse(
            findRegistration(
                congressCode,
                participantCongressCode,
                registrationCode
            )
        )
    }

    @Transactional(readOnly = true)
    fun search(
        congressCode: UUID,
        participantCongressCode: UUID,
        status: PresentationRegistrationStatus?,
        page: Int,
        size: Int
    ): PageResponse<PresentationRegistrationResponse> {

        participantCongressRepository
            .findByCodeAndCongressCodeWithDetails(
                participantCongressCode,
                congressCode
            )
            ?: throw ResourceNotFoundException(
                errorCode =
                    "PARTICIPANT_CONGRESS_NOT_FOUND",

                message =
                    "Inscripción del participante al congreso no encontrada"
            )

        val pageable =
            PageRequest.of(
                page,
                size,
                Sort.by(
                    Sort.Direction.DESC,
                    "registeredAt"
                )
            )

        val result =
            registrationRepository
                .findByParticipantCongress(
                    participantCongressCode =
                        participantCongressCode,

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

    private fun findParticipantCongressForUpdate(
        congressCode: UUID,
        participantCongressCode: UUID
    ): ParticipantCongressJpaEntity {

        return participantCongressRepository
            .findByCodeAndCongressCodeForUpdate(
                participantCongressCode,
                congressCode
            )
            ?: throw ResourceNotFoundException(
                errorCode =
                    "PARTICIPANT_CONGRESS_NOT_FOUND",

                message =
                    "Inscripción del participante al congreso no encontrada"
            )
    }

    private fun validateParticipantCongress(
        participantCongress:
        ParticipantCongressJpaEntity
    ) {

        /*
         * REGISTERED y OBSERVED siguen siendo estados
         * operativamente habilitados.
         */
        if (
            participantCongress.status !=
            ParticipantCongressStatus.REGISTERED
            &&
            participantCongress.status !=
            ParticipantCongressStatus.OBSERVED
        ) {
            throw BusinessRuleException(
                errorCode =
                    "PARTICIPANT_CONGRESS_NOT_ELIGIBLE",

                message =
                    "El participante no se encuentra habilitado para seleccionar presentaciones"
            )
        }

        if (
            !participantCongress
                .participant
                .isActive
        ) {
            throw BusinessRuleException(
                errorCode =
                    "PARTICIPANT_INACTIVE",

                message =
                    "El participante se encuentra inactivo"
            )
        }

        if (
            !participantCongress
                .congress
                .isActive
        ) {
            throw BusinessRuleException(
                errorCode =
                    "CONGRESS_INACTIVE",

                message =
                    "El congreso se encuentra inactivo"
            )
        }
    }

    private fun findValidSession(
        congressCode: UUID,
        sessionCode: UUID
    ): PresentationSessionJpaEntity {

        val session =
            sessionRepository
                .findByCodeAndCongressCodeWithDetails(
                    sessionCode =
                        sessionCode,

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PRESENTATION_SESSION_NOT_FOUND",

                    message =
                        "Sesión de presentación no encontrada"
                )

        if (!session.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "PRESENTATION_SESSION_INACTIVE",

                message =
                    "La sesión seleccionada está inactiva"
            )
        }

        if (!session.presentation.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "PRESENTATION_INACTIVE",

                message =
                    "La presentación seleccionada está inactiva"
            )
        }

        if (!session.timeBlock.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "TIME_BLOCK_INACTIVE",

                message =
                    "El bloque horario está inactivo"
            )
        }

        if (
            !session
                .timeBlock
                .conferenceDay
                .isActive
        ) {
            throw BusinessRuleException(
                errorCode =
                    "CONFERENCE_DAY_INACTIVE",

                message =
                    "El día del congreso está inactivo"
            )
        }

        if (!session.location.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "LOCATION_INACTIVE",

                message =
                    "La ubicación está inactiva"
            )
        }

        return session
    }

    private fun findRegistration(
        congressCode: UUID,
        participantCongressCode: UUID,
        registrationCode: UUID
    ): PresentationRegistrationJpaEntity {

        return registrationRepository
            .findByCodeWithDetails(
                registrationCode =
                    registrationCode,

                participantCongressCode =
                    participantCongressCode,

                congressCode =
                    congressCode
            )
            ?: throw ResourceNotFoundException(
                errorCode =
                    "PRESENTATION_REGISTRATION_NOT_FOUND",

                message =
                    "Inscripción a presentación no encontrada"
            )
    }

    private fun cancelRegistration(
        registration:
        PresentationRegistrationJpaEntity,

        reason: String?,

        cancellationSource:
        CancellationSource,

        cancelledByUserId: Long?
    ) {

        registration.status =
            PresentationRegistrationStatus.CANCELLED

        registration.cancelledAt =
            Instant.now()

        registration.cancellationReason =
            reason

        registration.cancellationSource =
            cancellationSource

        registration.cancelledByUserId =
            cancelledByUserId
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
        registration:
        PresentationRegistrationJpaEntity
    ): PresentationRegistrationResponse {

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

        return PresentationRegistrationResponse(
            code =
                registration.code,

            status =
                registration.status,

            registeredAt =
                registration.registeredAt,

            cancelledAt =
                registration.cancelledAt,

            cancellationReason =
                registration.cancellationReason,

            cancellationSource =
                registration.cancellationSource,

            participantCongressCode =
                registration
                    .participantCongress
                    .code,

            session =
                PresentationRegistrationResponse
                    .SessionSummary(
                        code =
                            session.code,

                        presentation =
                            PresentationRegistrationResponse
                                .PresentationSummary(
                                    code =
                                        presentation.code,

                                    title =
                                        presentation.title
                                ),

                        timeBlock =
                            PresentationRegistrationResponse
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
                            PresentationRegistrationResponse
                                .LocationSummary(
                                    code =
                                        location.code,

                                    name =
                                        location.name
                                )
                    )
        )
    }

    @Transactional(readOnly = true)
    fun searchBySession(
        congressCode: UUID,
        sessionCode: UUID,
        status: PresentationRegistrationStatus?,
        search: String?,
        page: Int,
        size: Int
    ): PageResponse<SessionParticipantRegistrationResponse> {
        sessionRepository.findByCodeAndCongressCodeWithDetails(
            sessionCode = sessionCode,
            congressCode = congressCode
        ) ?: throw ResourceNotFoundException(
            errorCode = "PRESENTATION_SESSION_NOT_FOUND",
            message = "Sesión no encontrada en el congreso"
        )

        val pageable = PageRequest.of(page, size)
        val pageResult = registrationRepository.findBySessionCodeAndCongressCode(
            sessionCode = sessionCode,
            congressCode = congressCode,
            status = status,
            search = search?.trim()?.ifBlank { null },
            pageable = pageable
        )

        val content = pageResult.content.map { pr ->
            val regId = requireNotNull(pr.id)
            val attendance = attendanceRepository.findByPresentationRegistrationId(regId)
            val hasAttended = attendance != null && attendance.status == AttendanceStatus.PRESENT
            val attendanceTime = if (hasAttended) attendance?.attendedAt else null
            val canCancel = !hasAttended && pr.status == PresentationRegistrationStatus.ACTIVE

            val pc = pr.participantCongress
            val participant = pc.participant
            val person = participant.person

            val fullName = listOfNotNull(
                person.names,
                person.paternalSurname,
                person.maternalSurname
            ).joinToString(" ")

            SessionParticipantRegistrationResponse(
                code = pr.code,
                status = pr.status,
                registeredAt = pr.registeredAt,
                cancelledAt = pr.cancelledAt,
                cancellationReason = pr.cancellationReason,
                cancellationSource = pr.cancellationSource,
                hasAttended = hasAttended,
                attendanceTime = attendanceTime,
                canCancel = canCancel,
                participant = SessionParticipantRegistrationResponse.ParticipantSummary(
                    participantCongressCode = pc.code,
                    participantCode = participant.code,
                    personCode = person.code,
                    documentNumber = person.documentNumber,
                    fullName = fullName,
                    email = person.email,
                    participantTypeName = participant.participantType.description,
                    professionalSchoolName = participant.professionalSchool?.name
                )
            )
        }

        return PageResponse(
            content = content,
            page = pageResult.number,
            size = pageResult.size,
            totalElements = pageResult.totalElements,
            totalPages = pageResult.totalPages,
            first = pageResult.isFirst,
            last = pageResult.isLast
        )
    }

    @Transactional
    fun cancelFromSession(
        congressCode: UUID,
        sessionCode: UUID,
        registrationCode: UUID,
        request: CancelPresentationRegistrationRequest,
        authentication: Authentication
    ): PresentationRegistrationResponse {
        val session = sessionRepository.findByCodeAndCongressCodeWithDetails(
            sessionCode = sessionCode,
            congressCode = congressCode
        ) ?: throw ResourceNotFoundException(
            errorCode = "PRESENTATION_SESSION_NOT_FOUND",
            message = "Sesión no encontrada en el congreso"
        )

        val registration = registrationRepository.findByCodeAndCongressCodeForUpdate(
            registrationCode = registrationCode,
            congressCode = congressCode
        ) ?: throw ResourceNotFoundException(
            errorCode = "PRESENTATION_REGISTRATION_NOT_FOUND",
            message = "Inscripción no encontrada en el congreso"
        )

        if (registration.presentationSession.code != sessionCode) {
            throw ConflictException(
                errorCode = "REGISTRATION_SESSION_MISMATCH",
                message = "La inscripción no corresponde a la sesión indicada"
            )
        }

        if (registration.status == PresentationRegistrationStatus.CANCELLED) {
            throw ConflictException(
                errorCode = "PRESENTATION_REGISTRATION_ALREADY_CANCELLED",
                message = "La inscripción ya se encuentra cancelada"
            )
        }

        val regId = requireNotNull(registration.id)
        val attendance = attendanceRepository.findByPresentationRegistrationId(regId)
        if (attendance != null && attendance.status == AttendanceStatus.PRESENT) {
            throw BusinessRuleException(
                errorCode = "ATTENDANCE_ALREADY_REGISTERED",
                message = "No se puede cancelar la inscripción porque el participante ya registró su asistencia"
            )
        }

        cancelRegistration(
            registration = registration,
            reason = normalizeOptionalText(request.reason),
            cancellationSource = CancellationSource.USER,
            cancelledByUserId = getCurrentInternalUserId(authentication)
        )

        val saved = registrationRepository.saveAndFlush(registration)

        val sessionId = requireNotNull(registration.presentationSession.id)
        val updatedCount = registrationRepository.countActiveByPresentationSessionId(sessionId).toInt()
        eventPublisher.publishEvent(
            PresentationRegistrationChangedEvent(
                type = "REGISTRATION_CHANGED",
                congressCode = congressCode,
                sessionCode = session.code,
                registeredCount = updatedCount,
                capacity = session.location.capacity,
                registrationCode = saved.code
            )
        )

        return toResponse(saved)
    }
}