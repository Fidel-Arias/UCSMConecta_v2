package com.ucsm.conecta.ucsmconecta.timeblock.application

import com.ucsm.conecta.ucsmconecta.conferenceday.infraestructure.persistence.ConferenceDayJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import com.ucsm.conecta.ucsmconecta.shared.exception.BusinessRuleException
import com.ucsm.conecta.ucsmconecta.shared.exception.ConflictException
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.shared.security.authorization.AuthenticatedUserResolver
import com.ucsm.conecta.ucsmconecta.shared.util.UuidV7Generator
import com.ucsm.conecta.ucsmconecta.timeblock.api.dto.CreateTimeBlockRequest
import com.ucsm.conecta.ucsmconecta.timeblock.api.dto.TimeBlockResponse
import com.ucsm.conecta.ucsmconecta.timeblock.api.dto.UpdateTimeBlockRequest
import com.ucsm.conecta.ucsmconecta.timeblock.infraestructure.persistence.TimeBlockJpaEntity
import com.ucsm.conecta.ucsmconecta.timeblock.infraestructure.persistence.TimeBlockJpaRepository
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalTime
import java.util.UUID

@Service
class TimeBlockService(

    private val timeBlockRepository:
    TimeBlockJpaRepository,

    private val conferenceDayRepository:
    ConferenceDayJpaRepository,

    private val userAccountRepository:
    UserAccountJpaRepository,

    private val authenticatedUserResolver:
    AuthenticatedUserResolver,

    private val uuidV7Generator:
    UuidV7Generator
) {

    @Transactional
    fun create(
        congressCode: UUID,
        dayCode: UUID,
        request: CreateTimeBlockRequest,
        authentication: Authentication
    ): TimeBlockResponse {

        val day =
            conferenceDayRepository
                .findByCodeAndCongressCode(
                    dayCode,
                    congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "CONFERENCE_DAY_NOT_FOUND",

                    message =
                        "Día del congreso no encontrado"
                )

        if (!day.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "CONFERENCE_DAY_INACTIVE",

                message =
                    "No se pueden crear bloques horarios en un día inactivo"
            )
        }

        if (!day.congress.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "CONGRESS_INACTIVE",

                message =
                    "No se pueden crear bloques horarios en un congreso inactivo"
            )
        }

        validateTimes(
            request.startTime,
            request.endTime
        )

        val dayId =
            requireNotNull(day.id)

        if (
            timeBlockRepository
                .existsByConferenceDayIdAndStartTimeAndEndTime(
                    conferenceDayId = dayId,
                    startTime = request.startTime,
                    endTime = request.endTime
                )
        ) {
            throw ConflictException(
                errorCode =
                    "TIME_BLOCK_ALREADY_EXISTS",

                message =
                    "Ya existe un bloque horario con el mismo rango en este día"
            )
        }

        val currentUserId =
            getCurrentInternalUserId(
                authentication
            )

        val timeBlock =
            TimeBlockJpaEntity(
                code =
                    uuidV7Generator.generate(),

                conferenceDay =
                    day,

                startTime =
                    request.startTime,

                endTime =
                    request.endTime,

                isActive =
                    true
            )

        timeBlock.createdByUserId =
            currentUserId

        timeBlock.updatedByUserId =
            currentUserId

        return toResponse(
            timeBlockRepository.save(
                timeBlock
            )
        )
    }

    @Transactional(readOnly = true)
    fun findByCode(
        congressCode: UUID,
        dayCode: UUID,
        timeBlockCode: UUID
    ): TimeBlockResponse {

        val timeBlock =
            timeBlockRepository
                .findByCodeWithContext(
                    timeBlockCode =
                        timeBlockCode,

                    dayCode =
                        dayCode,

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "TIME_BLOCK_NOT_FOUND",

                    message =
                        "Bloque horario no encontrado"
                )

        return toResponse(
            timeBlock
        )
    }

    @Transactional(readOnly = true)
    fun search(
        congressCode: UUID,
        dayCode: UUID,
        active: Boolean?,
        page: Int,
        size: Int
    ): PageResponse<TimeBlockResponse> {

        conferenceDayRepository
            .findByCodeAndCongressCode(
                dayCode,
                congressCode
            )
            ?: throw ResourceNotFoundException(
                errorCode =
                    "CONFERENCE_DAY_NOT_FOUND",

                message =
                    "Día del congreso no encontrado"
            )

        val pageable =
            PageRequest.of(
                page,
                size,
                Sort.by(
                    Sort.Direction.ASC,
                    "startTime"
                )
            )

        val result =
            timeBlockRepository
                .findByContext(
                    congressCode =
                        congressCode,

                    dayCode =
                        dayCode,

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
        dayCode: UUID,
        timeBlockCode: UUID,
        request: UpdateTimeBlockRequest,
        authentication: Authentication
    ): TimeBlockResponse {

        val timeBlock =
            timeBlockRepository
                .findByCodeWithContext(
                    timeBlockCode =
                        timeBlockCode,

                    dayCode =
                        dayCode,

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "TIME_BLOCK_NOT_FOUND",

                    message =
                        "Bloque horario no encontrado"
                )

        val newStartTime =
            request.startTime
                ?: timeBlock.startTime

        val newEndTime =
            request.endTime
                ?: timeBlock.endTime

        validateTimes(
            newStartTime,
            newEndTime
        )

        val changedRange =
            newStartTime != timeBlock.startTime ||
                    newEndTime != timeBlock.endTime

        if (changedRange) {

            val dayId =
                requireNotNull(
                    timeBlock.conferenceDay.id
                )

            if (
                timeBlockRepository
                    .existsByConferenceDayIdAndStartTimeAndEndTime(
                        conferenceDayId =
                            dayId,

                        startTime =
                            newStartTime,

                        endTime =
                            newEndTime
                    )
            ) {
                throw ConflictException(
                    errorCode =
                        "TIME_BLOCK_ALREADY_EXISTS",

                    message =
                        "Ya existe un bloque horario con el mismo rango en este día"
                )
            }

            timeBlock.startTime =
                newStartTime

            timeBlock.endTime =
                newEndTime
        }

        request.isActive?.let {
            timeBlock.isActive = it
        }

        timeBlock.updatedByUserId =
            getCurrentInternalUserId(
                authentication
            )

        return toResponse(
            timeBlockRepository.save(
                timeBlock
            )
        )
    }

    private fun validateTimes(
        startTime: LocalTime,
        endTime: LocalTime
    ) {

        if (!startTime.isBefore(endTime)) {

            throw BusinessRuleException(
                errorCode =
                    "INVALID_TIME_BLOCK_RANGE",

                message =
                    "La hora de inicio debe ser anterior a la hora de fin"
            )
        }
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
        timeBlock: TimeBlockJpaEntity
    ): TimeBlockResponse {

        val day =
            timeBlock.conferenceDay

        return TimeBlockResponse(
            id =
                timeBlock.id,

            code =
                timeBlock.code,

            startTime =
                timeBlock.startTime,

            endTime =
                timeBlock.endTime,

            isActive =
                timeBlock.isActive,

            conferenceDay =
                TimeBlockResponse
                    .ConferenceDaySummary(
                        code =
                            day.code,

                        date =
                            day.date
                    ),

            createdAt =
                timeBlock.createdAt,

            updatedAt =
                timeBlock.updatedAt
        )
    }
}