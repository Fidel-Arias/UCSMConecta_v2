package com.ucsm.conecta.ucsmconecta.me.application

import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import com.ucsm.conecta.ucsmconecta.me.api.dto.CancelMyRegistrationRequest
import com.ucsm.conecta.ucsmconecta.me.api.dto.CreateMyRegistrationRequest
import com.ucsm.conecta.ucsmconecta.me.api.dto.MyRegistrationResponse
import com.ucsm.conecta.ucsmconecta.me.api.dto.SwitchMyRegistrationRequest
import com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaEntity
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationregistration.domain.CancellationSource
import com.ucsm.conecta.ucsmconecta.presentationregistration.domain.PresentationRegistrationStatus
import com.ucsm.conecta.ucsmconecta.presentationregistration.infraestructure.persistence.PresentationRegistrationJpaEntity
import com.ucsm.conecta.ucsmconecta.presentationregistration.infraestructure.persistence.PresentationRegistrationJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationsession.infraestructure.persistence.PresentationSessionJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.exception.BusinessRuleException
import com.ucsm.conecta.ucsmconecta.shared.exception.ConflictException
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.shared.security.authorization.AuthenticatedUserResolver
import com.ucsm.conecta.ucsmconecta.shared.util.UuidV7Generator
import com.ucsm.conecta.ucsmconecta.presentationregistration.application.event.PresentationRegistrationChangedEvent
import org.springframework.context.ApplicationEventPublisher
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import com.ucsm.conecta.ucsmconecta.attendance.infraestructure.persistence.AttendanceJpaRepository
import java.util.UUID

@Service
class MeRegistrationService(

    private val currentParticipantResolver:
    CurrentParticipantResolver,

    private val participantCongressRepository:
    ParticipantCongressJpaRepository,

    private val registrationRepository:
    PresentationRegistrationJpaRepository,

    private val sessionRepository:
    PresentationSessionJpaRepository,

    private val attendanceRepository:
    AttendanceJpaRepository,

    private val authenticatedUserResolver:
    AuthenticatedUserResolver,

    private val userAccountRepository:
    UserAccountJpaRepository,

    private val uuidV7Generator:
    UuidV7Generator,

    private val eventPublisher:
    ApplicationEventPublisher
) {

    @Transactional(readOnly = true)
    fun findAll(
        congressCode: UUID,
        authentication: Authentication
    ): List<MyRegistrationResponse> {

        val pc =
            resolveParticipantCongress(
                congressCode,
                authentication,
                lock = false
            )

        return registrationRepository
            .findAllByParticipantCongressIdWithDetails(
                requireNotNull(pc.id)
            )
            .map(::toResponse)
    }

    @Transactional
    fun create(
        congressCode: UUID,
        request: CreateMyRegistrationRequest,
        authentication: Authentication
    ): MyRegistrationResponse {

        val pc =
            resolveParticipantCongress(
                congressCode,
                authentication,
                lock = true
            )

        validateEligible(pc)

        val session =
            sessionRepository
                .findByCodeAndCongressCodeWithDetails(
                    request.presentationSessionCode,
                    congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode = "PRESENTATION_SESSION_NOT_FOUND",
                    message = "Sesión de presentación no encontrada"
                )

        if (
            !session.isActive ||
            !session.presentation.isActive ||
            !session.timeBlock.isActive ||
            !session.timeBlock.conferenceDay.isActive ||
            !session.location.isActive
        ) {
            throw BusinessRuleException(
                errorCode = "PRESENTATION_SESSION_NOT_AVAILABLE",
                message = "La sesión seleccionada no se encuentra disponible"
            )
        }

        val capacity = session.location.capacity
        val sessionId = requireNotNull(session.id)
        if (capacity != null) {
            val currentActiveCount = registrationRepository.countActiveByPresentationSessionId(sessionId)
            if (currentActiveCount >= capacity) {
                throw BusinessRuleException(
                    errorCode = "LOCATION_CAPACITY_FULL",
                    message = "${session.location.name} ha llegado a su capacidad máxima"
                )
            }
        }

        val pcId =
            requireNotNull(pc.id)

        val blockId =
            requireNotNull(session.timeBlock.id)

        val existing =
            registrationRepository
                .findByParticipantCongressIdAndTimeBlockIdAndStatus(
                    pcId,
                    blockId,
                    PresentationRegistrationStatus.ACTIVE
                )

        if (existing != null) {
            throw ConflictException(
                errorCode =
                    "ACTIVE_PRESENTATION_REGISTRATION_ALREADY_EXISTS",

                message =
                    "Ya existe una presentación seleccionada para este bloque"
            )
        }

        val registration =
            PresentationRegistrationJpaEntity(
                code =
                    uuidV7Generator.generate(),

                participantCongress =
                    pc,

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
    fun switch(
        congressCode: UUID,
        registrationCode: UUID,
        request: SwitchMyRegistrationRequest,
        authentication: Authentication
    ): MyRegistrationResponse {

        val pc =
            resolveParticipantCongress(
                congressCode,
                authentication,
                lock = true
            )

        validateEligible(pc)

        val pcId =
            requireNotNull(pc.id)

        val current =
            registrationRepository
                .findMyRegistrationWithDetails(
                    registrationCode =
                        registrationCode,

                    participantCongressId =
                        pcId,

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "MY_PRESENTATION_REGISTRATION_NOT_FOUND",

                    message =
                        "Inscripción a presentación no encontrada"
                )

        if (
            current.status !=
            PresentationRegistrationStatus.ACTIVE
        ) {
            throw ConflictException(
                errorCode =
                    "PRESENTATION_REGISTRATION_NOT_ACTIVE",

                message =
                    "La inscripción actual ya no se encuentra activa"
            )
        }

        val currentRegId = requireNotNull(current.id)
        if (attendanceRepository.existsByPresentationRegistrationId(currentRegId)) {
            throw BusinessRuleException(
                errorCode =
                    "ATTENDANCE_ALREADY_REGISTERED",

                message =
                    "No se puede cambiar la inscripción porque la asistencia ya fue registrada"
            )
        }

        val newSession =
            sessionRepository
                .findByCodeAndCongressCodeWithDetails(
                    request.presentationSessionCode,
                    congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PRESENTATION_SESSION_NOT_FOUND",

                    message =
                        "Sesión de presentación no encontrada"
                )

        if (!newSession.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "PRESENTATION_SESSION_NOT_AVAILABLE",

                message =
                    "La nueva sesión no se encuentra disponible"
            )
        }

        val newSessionCapacity = newSession.location.capacity
        val newSessionId = requireNotNull(newSession.id)
        if (newSessionCapacity != null) {
            val currentActiveCount = registrationRepository.countActiveByPresentationSessionId(newSessionId)
            if (currentActiveCount >= newSessionCapacity) {
                throw BusinessRuleException(
                    errorCode = "LOCATION_CAPACITY_FULL",
                    message = "${newSession.location.name} ha llegado a su capacidad máxima"
                )
            }
        }

        if (
            current.timeBlock.id !=
            newSession.timeBlock.id
        ) {
            throw BusinessRuleException(
                errorCode =
                    "PRESENTATION_SESSION_DIFFERENT_TIME_BLOCK",

                message =
                    "Solo puede cambiar a otra presentación del mismo bloque horario"
            )
        }

        if (
            current.presentationSession.id ==
            newSession.id
        ) {
            throw ConflictException(
                errorCode =
                    "PRESENTATION_SESSION_ALREADY_SELECTED",

                message =
                    "La sesión indicada ya está seleccionada"
            )
        }

        val currentUserId =
            getCurrentUserId(authentication)

        val oldSessionCode = current.presentationSession.code
        val oldSessionId = requireNotNull(current.presentationSession.id)
        val oldSessionCapacity = current.presentationSession.location.capacity

        current.status =
            PresentationRegistrationStatus.CANCELLED

        current.cancelledAt =
            Instant.now()

        current.cancellationReason =
            "Cambio de presentación realizado por el participante"

        current.cancellationSource =
            CancellationSource.PARTICIPANT

        current.cancelledByUserId =
            currentUserId

        /*
         * Importante por el índice parcial:
         *
         * primero hacemos persistir la cancelación
         * del ACTIVE anterior y después insertamos
         * el nuevo ACTIVE.
         */
        registrationRepository
            .saveAndFlush(current)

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
                    pc,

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
                capacity = newSessionCapacity
            )
        )

        return toResponse(savedNew)
    }

    @Transactional
    fun cancel(
        congressCode: UUID,
        registrationCode: UUID,
        request: CancelMyRegistrationRequest,
        authentication: Authentication
    ): MyRegistrationResponse {

        val pc =
            resolveParticipantCongress(
                congressCode,
                authentication,
                lock = true
            )

        val registration =
            registrationRepository
                .findMyRegistrationWithDetails(
                    registrationCode =
                        registrationCode,

                    participantCongressId =
                        requireNotNull(pc.id),

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "MY_PRESENTATION_REGISTRATION_NOT_FOUND",

                    message =
                        "Inscripción a presentación no encontrada"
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

        registration.status =
            PresentationRegistrationStatus.CANCELLED

        registration.cancelledAt =
            Instant.now()

        registration.cancellationReason =
            normalizeOptionalText(
                request.reason
            )

        registration.cancellationSource =
            CancellationSource.PARTICIPANT

        registration.cancelledByUserId =
            getCurrentUserId(
                authentication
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

    private fun resolveParticipantCongress(
        congressCode: UUID,
        authentication: Authentication,
        lock: Boolean
    ): ParticipantCongressJpaEntity {

        val participant =
            currentParticipantResolver
                .resolve(authentication)

        val participantId =
            requireNotNull(
                participant.id
            )

        val pc =
            if (lock) {

                /*
                 * Si ya tienes exactamente este método,
                 * úsalo.
                 */
                participantCongressRepository
                    .findByParticipantIdAndCongressCodeForUpdate(
                        participantId,
                        congressCode
                    )

            } else {

                participantCongressRepository
                    .findByParticipantIdAndCongressCodeWithDetails(
                        participantId,
                        congressCode
                    )
            }

        return pc
            ?: throw ResourceNotFoundException(
                errorCode =
                    "MY_CONGRESS_NOT_FOUND",

                message =
                    "El participante no se encuentra inscrito en este congreso"
            )
    }

    private fun validateEligible(
        pc: ParticipantCongressJpaEntity
    ) {

        if (
            pc.status != ParticipantCongressStatus.REGISTERED &&
            pc.status != ParticipantCongressStatus.OBSERVED
        ) {
            throw BusinessRuleException(
                errorCode =
                    "PARTICIPANT_CONGRESS_NOT_ELIGIBLE",

                message =
                    "El participante no está habilitado para seleccionar presentaciones"
            )
        }

        if (!pc.congress.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "CONGRESS_INACTIVE",

                message =
                    "El congreso se encuentra inactivo"
            )
        }
    }

    private fun getCurrentUserId(
        authentication: Authentication
    ): Long {

        val userCode =
            authenticatedUserResolver
                .getUserCode(authentication)

        val user =
            userAccountRepository
                .findByCode(userCode)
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

    private fun toResponse(
        registration:
        PresentationRegistrationJpaEntity
    ): MyRegistrationResponse {

        val session =
            registration.presentationSession

        val presentation =
            session.presentation

        val location =
            session.location

        val block =
            registration.timeBlock

        val day =
            block.conferenceDay

        return MyRegistrationResponse(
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

            session =
                MyRegistrationResponse.SessionSummary(
                    code =
                        session.code,

                    presentation =
                        MyRegistrationResponse.PresentationSummary(
                            code =
                                presentation.code,

                            title =
                                presentation.title,

                            description =
                                presentation.description
                        ),

                    timeBlock =
                        MyRegistrationResponse.TimeBlockSummary(
                            code =
                                block.code,

                            date =
                                day.date,

                            startTime =
                                block.startTime,

                            endTime =
                                block.endTime
                        ),

                    location =
                        MyRegistrationResponse.LocationSummary(
                            code =
                                location.code,

                            name =
                                location.name
                        )
                )
        )
    }
}