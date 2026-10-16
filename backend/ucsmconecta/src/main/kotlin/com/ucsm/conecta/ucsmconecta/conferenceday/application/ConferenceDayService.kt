package com.ucsm.conecta.ucsmconecta.conferenceday.application

import com.ucsm.conecta.ucsmconecta.conferenceday.api.dto.ConferenceDayResponse
import com.ucsm.conecta.ucsmconecta.conferenceday.api.dto.CreateConferenceDayRequest
import com.ucsm.conecta.ucsmconecta.conferenceday.api.dto.UpdateConferenceDayRequest
import com.ucsm.conecta.ucsmconecta.conferenceday.infraestructure.persistence.ConferenceDayJpaEntity
import com.ucsm.conecta.ucsmconecta.conferenceday.infraestructure.persistence.ConferenceDayJpaRepository
import com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence.CongressJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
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
import java.time.LocalDate
import java.util.UUID

@Service
class ConferenceDayService(

    private val conferenceDayRepository:
    ConferenceDayJpaRepository,

    private val congressRepository:
    CongressJpaRepository,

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
        request: CreateConferenceDayRequest,
        authentication: Authentication
    ): ConferenceDayResponse {

        val congress =
            congressRepository
                .findByCodeWithProfessionalSchool(congressCode)
                ?: throw ResourceNotFoundException(
                    errorCode = "CONGRESS_NOT_FOUND",
                    message = "Congreso no encontrado"
                )

        if (!congress.isActive) {
            throw BusinessRuleException(
                errorCode = "CONGRESS_INACTIVE",
                message = "No se pueden crear días en un congreso inactivo"
            )
        }

        validateDateInsideCongress(
            date = request.date,
            startDate = congress.startDate,
            endDate = congress.endDate
        )

        val congressId =
            requireNotNull(congress.id)

        if (
            conferenceDayRepository
                .existsByCongressIdAndDate(
                    congressId,
                    request.date
                )
        ) {
            throw ConflictException(
                errorCode = "CONFERENCE_DAY_ALREADY_EXISTS",
                message = "Ya existe un día registrado con esa fecha en el congreso"
            )
        }

        val currentUserId =
            getCurrentInternalUserId(authentication)

        val conferenceDay =
            ConferenceDayJpaEntity(
                code = uuidV7Generator.generate(),
                congress = congress,
                date = request.date,
                isActive = true
            )

        conferenceDay.createdByUserId =
            currentUserId

        conferenceDay.updatedByUserId =
            currentUserId

        return toResponse(
            conferenceDayRepository.save(
                conferenceDay
            )
        )
    }

    @Transactional(readOnly = true)
    fun findByCode(
        congressCode: UUID,
        dayCode: UUID
    ): ConferenceDayResponse {

        val day =
            conferenceDayRepository
                .findByCodeAndCongressCode(
                    dayCode,
                    congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode = "CONFERENCE_DAY_NOT_FOUND",
                    message = "Día del congreso no encontrado"
                )

        return toResponse(day)
    }

    @Transactional(readOnly = true)
    fun search(
        congressCode: UUID,
        active: Boolean?,
        page: Int,
        size: Int
    ): PageResponse<ConferenceDayResponse> {

        congressRepository
            .findByCodeWithProfessionalSchool(congressCode)
            ?: throw ResourceNotFoundException(
                errorCode = "CONGRESS_NOT_FOUND",
                message = "Congreso no encontrado"
            )

        val pageable =
            PageRequest.of(
                page,
                size,
                Sort.by(
                    Sort.Direction.ASC,
                    "date"
                )
            )

        val result =
            conferenceDayRepository
                .findByCongressCode(
                    congressCode = congressCode,
                    active = active,
                    pageable = pageable
                )

        return PageResponse(
            content =
                result.content.map {
                    toResponse(it)
                },

            page = result.number,
            size = result.size,
            totalElements = result.totalElements,
            totalPages = result.totalPages,
            first = result.isFirst,
            last = result.isLast
        )
    }

    @Transactional
    fun update(
        congressCode: UUID,
        dayCode: UUID,
        request: UpdateConferenceDayRequest,
        authentication: Authentication
    ): ConferenceDayResponse {

        val day =
            conferenceDayRepository
                .findByCodeAndCongressCode(
                    dayCode,
                    congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode = "CONFERENCE_DAY_NOT_FOUND",
                    message = "Día del congreso no encontrado"
                )

        request.date?.let { newDate ->

            validateDateInsideCongress(
                date = newDate,
                startDate = day.congress.startDate,
                endDate = day.congress.endDate
            )

            if (newDate != day.date) {

                val congressId =
                    requireNotNull(
                        day.congress.id
                    )

                if (
                    conferenceDayRepository
                        .existsByCongressIdAndDate(
                            congressId,
                            newDate
                        )
                ) {
                    throw ConflictException(
                        errorCode =
                            "CONFERENCE_DAY_ALREADY_EXISTS",

                        message =
                            "Ya existe un día registrado con esa fecha en el congreso"
                    )
                }

                day.date =
                    newDate
            }
        }

        request.isActive?.let {
            day.isActive = it
        }

        day.updatedByUserId =
            getCurrentInternalUserId(
                authentication
            )

        return toResponse(
            conferenceDayRepository.save(day)
        )
    }

    private fun validateDateInsideCongress(
        date: LocalDate,
        startDate: LocalDate,
        endDate: LocalDate
    ) {

        if (
            date.isBefore(startDate) ||
            date.isAfter(endDate)
        ) {
            throw BusinessRuleException(
                errorCode =
                    "CONFERENCE_DAY_OUTSIDE_CONGRESS_RANGE",

                message =
                    "La fecha debe encontrarse dentro del período del congreso"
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
        day: ConferenceDayJpaEntity
    ): ConferenceDayResponse {

        return ConferenceDayResponse(
            code = day.code,
            date = day.date,
            isActive = day.isActive,

            congress =
                ConferenceDayResponse
                    .CongressSummary(
                        code = day.congress.code,
                        acronym = day.congress.acronym,
                        name = day.congress.name
                    ),

            createdAt = day.createdAt,
            updatedAt = day.updatedAt
        )
    }
}