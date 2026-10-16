package com.ucsm.conecta.ucsmconecta.presentationsession.application

import com.ucsm.conecta.ucsmconecta.location.infraestructure.persistence.LocationJpaRepository
import com.ucsm.conecta.ucsmconecta.presentation.infraestructure.persistence.PresentationJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationsession.api.dto.CreatePresentationSessionRequest
import com.ucsm.conecta.ucsmconecta.presentationsession.api.dto.PresentationSessionResponse
import com.ucsm.conecta.ucsmconecta.presentationsession.api.dto.UpdatePresentationSessionRequest
import com.ucsm.conecta.ucsmconecta.presentationsession.infraestructure.persistence.PresentationSessionJpaEntity
import com.ucsm.conecta.ucsmconecta.presentationsession.infraestructure.persistence.PresentationSessionJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import com.ucsm.conecta.ucsmconecta.shared.exception.BusinessRuleException
import com.ucsm.conecta.ucsmconecta.shared.exception.ConflictException
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.shared.security.authorization.AuthenticatedUserResolver
import com.ucsm.conecta.ucsmconecta.shared.util.UuidV7Generator
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import com.ucsm.conecta.ucsmconecta.timeblock.infraestructure.persistence.TimeBlockJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationregistration.infraestructure.persistence.PresentationRegistrationJpaRepository
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class PresentationSessionService(

    private val presentationSessionRepository:
    PresentationSessionJpaRepository,

    private val presentationRepository:
    PresentationJpaRepository,

    private val timeBlockRepository:
    TimeBlockJpaRepository,

    private val locationRepository:
    LocationJpaRepository,

    private val userAccountRepository:
    UserAccountJpaRepository,

    private val presentationRegistrationRepository:
    PresentationRegistrationJpaRepository,

    private val authenticatedUserResolver:
    AuthenticatedUserResolver,

    private val uuidV7Generator:
    UuidV7Generator
) {

    @Transactional
    fun create(
        congressCode: UUID,
        request: CreatePresentationSessionRequest,
        authentication: Authentication
    ): PresentationSessionResponse {

        val presentation =
            presentationRepository
                .findByCodeAndCongressCode(
                    presentationCode =
                        request.presentationCode,

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PRESENTATION_NOT_FOUND",

                    message =
                        "Presentación no encontrada"
                )

        if (!presentation.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "PRESENTATION_INACTIVE",

                message =
                    "No se puede programar una presentación inactiva"
            )
        }

        /*
         * Buscamos el bloque dentro del mismo congreso.
         *
         * Como el request no contiene dayCode,
         * necesitamos un método específico.
         */
        val timeBlock =
            timeBlockRepository
                .findByCodeAndCongressCode(
                    timeBlockCode =
                        request.timeBlockCode,

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "TIME_BLOCK_NOT_FOUND",

                    message =
                        "Bloque horario no encontrado"
                )

        if (!timeBlock.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "TIME_BLOCK_INACTIVE",

                message =
                    "No se puede usar un bloque horario inactivo"
            )
        }

        if (!timeBlock.conferenceDay.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "CONFERENCE_DAY_INACTIVE",

                message =
                    "El día del congreso se encuentra inactivo"
            )
        }

        val location =
            locationRepository
                .findByCode(
                    request.locationCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "LOCATION_NOT_FOUND",

                    message =
                        "Ubicación no encontrada"
                )

        if (!location.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "LOCATION_INACTIVE",

                message =
                    "No se puede usar una ubicación inactiva"
            )
        }

        validateCongressConsistency(
            presentationCongressCode =
                presentation.congress.code,

            timeBlockCongressCode =
                timeBlock
                    .conferenceDay
                    .congress
                    .code,

            expectedCongressCode =
                congressCode
        )

        val presentationId =
            requireNotNull(
                presentation.id
            )

        val timeBlockId =
            requireNotNull(
                timeBlock.id
            )

        val locationId =
            requireNotNull(
                location.id
            )

        if (
            presentationSessionRepository
                .existsByPresentationIdAndTimeBlockId(
                    presentationId =
                        presentationId,

                    timeBlockId =
                        timeBlockId
                )
        ) {
            throw ConflictException(
                errorCode =
                    "PRESENTATION_ALREADY_SCHEDULED_IN_TIME_BLOCK",

                message =
                    "La presentación ya se encuentra programada en este bloque horario"
            )
        }

        if (
            presentationSessionRepository
                .existsByTimeBlockIdAndLocationId(
                    timeBlockId =
                        timeBlockId,

                    locationId =
                        locationId
                )
        ) {
            throw ConflictException(
                errorCode =
                    "LOCATION_ALREADY_OCCUPIED_IN_TIME_BLOCK",

                message =
                    "La ubicación ya tiene una sesión programada en este bloque horario"
            )
        }

        val currentUserId =
            getCurrentInternalUserId(
                authentication
            )

        val session =
            PresentationSessionJpaEntity(
                code =
                    uuidV7Generator.generate(),

                presentation =
                    presentation,

                timeBlock =
                    timeBlock,

                location =
                    location,

                isActive =
                    true
            )

        session.createdByUserId =
            currentUserId

        session.updatedByUserId =
            currentUserId

        return toResponse(
            presentationSessionRepository
                .save(session)
        )
    }

    @Transactional(readOnly = true)
    fun findByCode(
        congressCode: UUID,
        sessionCode: UUID
    ): PresentationSessionResponse {

        val session =
            findEntity(
                congressCode,
                sessionCode
            )

        return toResponse(session)
    }

    @Transactional(readOnly = true)
    fun search(
        congressCode: UUID,
        dayCode: UUID?,
        timeBlockCode: UUID?,
        active: Boolean?,
        page: Int,
        size: Int
    ): PageResponse<PresentationSessionResponse> {

        val pageable =
            PageRequest.of(
                page,
                size,
                Sort.by(
                    Sort.Order.asc(
                        "timeBlock.conferenceDay.date"
                    ),
                    Sort.Order.asc(
                        "timeBlock.startTime"
                    )
                )
            )

        val result =
            presentationSessionRepository
                .search(
                    congressCode =
                        congressCode,

                    dayCode =
                        dayCode,

                    timeBlockCode =
                        timeBlockCode,

                    active =
                        active,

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

    @Transactional
    fun update(
        congressCode: UUID,
        sessionCode: UUID,
        request: UpdatePresentationSessionRequest,
        authentication: Authentication
    ): PresentationSessionResponse {

        val session =
            findEntity(
                congressCode,
                sessionCode
            )

        val newPresentation =
            request.presentationCode
                ?.let {
                    presentationRepository
                        .findByCodeAndCongressCode(
                            presentationCode = it,
                            congressCode = congressCode
                        )
                        ?: throw ResourceNotFoundException(
                            errorCode =
                                "PRESENTATION_NOT_FOUND",

                            message =
                                "Presentación no encontrada"
                        )
                }
                ?: session.presentation

        if (!newPresentation.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "PRESENTATION_INACTIVE",

                message =
                    "No se puede usar una presentación inactiva"
            )
        }

        val newTimeBlock =
            request.timeBlockCode
                ?.let {
                    timeBlockRepository
                        .findByCodeAndCongressCode(
                            timeBlockCode = it,
                            congressCode = congressCode
                        )
                        ?: throw ResourceNotFoundException(
                            errorCode =
                                "TIME_BLOCK_NOT_FOUND",

                            message =
                                "Bloque horario no encontrado"
                        )
                }
                ?: session.timeBlock

        if (!newTimeBlock.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "TIME_BLOCK_INACTIVE",

                message =
                    "No se puede usar un bloque horario inactivo"
            )
        }

        val newLocation =
            request.locationCode
                ?.let {
                    locationRepository
                        .findByCode(it)
                        ?: throw ResourceNotFoundException(
                            errorCode =
                                "LOCATION_NOT_FOUND",

                            message =
                                "Ubicación no encontrada"
                        )
                }
                ?: session.location

        if (!newLocation.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "LOCATION_INACTIVE",

                message =
                    "No se puede usar una ubicación inactiva"
            )
        }

        validateCongressConsistency(
            presentationCongressCode =
                newPresentation.congress.code,

            timeBlockCongressCode =
                newTimeBlock
                    .conferenceDay
                    .congress
                    .code,

            expectedCongressCode =
                congressCode
        )

        val sessionId =
            requireNotNull(
                session.id
            )

        val presentationId =
            requireNotNull(
                newPresentation.id
            )

        val timeBlockId =
            requireNotNull(
                newTimeBlock.id
            )

        val locationId =
            requireNotNull(
                newLocation.id
            )

        if (
            presentationSessionRepository
                .existsPresentationBlockExcludingSession(
                    presentationId =
                        presentationId,

                    timeBlockId =
                        timeBlockId,

                    sessionId =
                        sessionId
                )
        ) {
            throw ConflictException(
                errorCode =
                    "PRESENTATION_ALREADY_SCHEDULED_IN_TIME_BLOCK",

                message =
                    "La presentación ya se encuentra programada en este bloque horario"
            )
        }

        if (
            presentationSessionRepository
                .existsLocationBlockExcludingSession(
                    timeBlockId =
                        timeBlockId,

                    locationId =
                        locationId,

                    sessionId =
                        sessionId
                )
        ) {
            throw ConflictException(
                errorCode =
                    "LOCATION_ALREADY_OCCUPIED_IN_TIME_BLOCK",

                message =
                    "La ubicación ya tiene una sesión programada en este bloque horario"
            )
        }

        session.presentation =
            newPresentation

        session.timeBlock =
            newTimeBlock

        session.location =
            newLocation

        request.isActive?.let {
            session.isActive = it
        }

        session.updatedByUserId =
            getCurrentInternalUserId(
                authentication
            )

        return toResponse(
            presentationSessionRepository
                .save(session)
        )
    }

    private fun validateCongressConsistency(
        presentationCongressCode: UUID,
        timeBlockCongressCode: UUID,
        expectedCongressCode: UUID
    ) {

        if (
            presentationCongressCode !=
            expectedCongressCode
            ||
            timeBlockCongressCode !=
            expectedCongressCode
        ) {
            throw BusinessRuleException(
                errorCode =
                    "PRESENTATION_SESSION_CONGRESS_MISMATCH",

                message =
                    "La presentación y el bloque horario deben pertenecer al mismo congreso"
            )
        }
    }

    private fun findEntity(
        congressCode: UUID,
        sessionCode: UUID
    ): PresentationSessionJpaEntity {

        return presentationSessionRepository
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
    }

    private fun getCurrentInternalUserId(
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

        return requireNotNull(user.id)
    }

    private fun toResponse(
        session:
        PresentationSessionJpaEntity
    ): PresentationSessionResponse {

        val presentation =
            session.presentation

        val block =
            session.timeBlock

        val day =
            block.conferenceDay

        val location =
            session.location

        val sessionId = session.id
        val registeredCount = if (sessionId != null) {
            presentationRegistrationRepository.countActiveByPresentationSessionId(sessionId).toInt()
        } else {
            0
        }

        return PresentationSessionResponse(
            code =
                session.code,

            isActive =
                session.isActive,

            presentation =
                PresentationSessionResponse
                    .PresentationSummary(
                        code =
                            presentation.code,

                        title =
                            presentation.title
                    ),

            timeBlock =
                PresentationSessionResponse
                    .TimeBlockSummary(
                        id =
                            block.id,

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
                PresentationSessionResponse
                    .LocationSummary(
                        code =
                            location.code,

                        name =
                            location.name,

                        capacity =
                            location.capacity
                    ),

            registeredCount =
                registeredCount,

            createdAt =
                session.createdAt,

            updatedAt =
                session.updatedAt
        )
    }
}