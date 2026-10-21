package com.ucsm.conecta.ucsmconecta.refreshment.application

import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaEntity
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaRepository
import com.ucsm.conecta.ucsmconecta.refreshment.api.dto.CancelRefreshmentRequest
import com.ucsm.conecta.ucsmconecta.refreshment.api.dto.CreateRefreshmentRequest
import com.ucsm.conecta.ucsmconecta.refreshment.api.dto.RefreshmentResponse
import com.ucsm.conecta.ucsmconecta.refreshment.domain.RefreshmentStatus
import com.ucsm.conecta.ucsmconecta.refreshment.infraestructure.persistence.RefreshmentJpaEntity
import com.ucsm.conecta.ucsmconecta.refreshment.infraestructure.persistence.RefreshmentJpaRepository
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
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

@Service
class RefreshmentService(

    private val refreshmentRepository:
    RefreshmentJpaRepository,

    private val participantCongressRepository:
    ParticipantCongressJpaRepository,

    private val userAccountRepository:
    UserAccountJpaRepository,

    private val authenticatedUserResolver:
    AuthenticatedUserResolver,

    private val uuidV7Generator:
    UuidV7Generator
) {

    companion object {
        private val CONGRESS_ZONE =
            ZoneId.of("America/Lima")
    }

    @Transactional
    fun deliver(
        congressCode: UUID,
        request: CreateRefreshmentRequest,
        authentication: Authentication
    ): RefreshmentResponse {

        /*
         * Bloqueo fundamental.
         *
         * Dos operadores podrían escanear al mismo
         * participante prácticamente al mismo tiempo.
         */
        val participantCongress =
            participantCongressRepository
                .findByCodeAndCongressCodeForUpdate(
                    participantCongressCode =
                        request.participantCongressCode,

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PARTICIPANT_CONGRESS_NOT_FOUND",

                    message =
                        "Inscripción del participante al congreso no encontrada"
                )

        validateParticipantCongress(
            participantCongress
        )

        val congress =
            participantCongress.congress

        val today =
            LocalDate.now(
                CONGRESS_ZONE
            )

        /*
         * La entrega solo corresponde a días
         * comprendidos dentro del congreso.
         */
        if (
            today.isBefore(congress.startDate) ||
            today.isAfter(congress.endDate)
        ) {
            throw BusinessRuleException(
                errorCode =
                    "REFRESHMENT_OUTSIDE_CONGRESS_DATE",

                message =
                    "No se pueden registrar refrigerios fuera de las fechas del congreso"
            )
        }

        val participantCongressId =
            requireNotNull(
                participantCongress.id
            )

        val startOfDay =
            today
                .atStartOfDay(CONGRESS_ZONE)
                .toInstant()

        val startOfNextDay =
            today
                .plusDays(1)
                .atStartOfDay(CONGRESS_ZONE)
                .toInstant()

        /*
         * Solo DELIVERED cuenta.
         * CANCELLED deja de consumir cupo.
         */
        val deliveredToday =
            refreshmentRepository
                .countByParticipantCongressIdAndStatusAndDeliveredAtGreaterThanEqualAndDeliveredAtLessThan(
                    participantCongressId =
                        participantCongressId,

                    status =
                        RefreshmentStatus.DELIVERED,

                    start =
                        startOfDay,

                    end =
                        startOfNextDay
                )

        val deliveredTotal =
            refreshmentRepository
                .countByParticipantCongressIdAndStatus(
                    participantCongressId =
                        participantCongressId,

                    status =
                        RefreshmentStatus.DELIVERED
                )

        if (
            deliveredToday >=
            congress.dailyRefreshmentLimit.toLong()
        ) {
            throw ConflictException(
                errorCode =
                    "DAILY_REFRESHMENT_LIMIT_REACHED",

                message =
                    "El participante alcanzó el límite diario de refrigerios"
            )
        }

        if (
            deliveredTotal >=
            congress.maxRefreshmentsAllowed.toLong()
        ) {
            throw ConflictException(
                errorCode =
                    "MAX_REFRESHMENT_LIMIT_REACHED",

                message =
                    "El participante alcanzó el límite total de refrigerios del congreso"
            )
        }

        val currentUserId =
            getCurrentInternalUserId(
                authentication
            )

        val refreshment =
            RefreshmentJpaEntity(
                code =
                    uuidV7Generator.generate(),

                participantCongress =
                    participantCongress,

                status =
                    RefreshmentStatus.DELIVERED
            )

        refreshment.deliveredByUserId =
            currentUserId

        val saved =
            refreshmentRepository.save(
                refreshment
            )

        /*
         * Como acabamos de crear uno:
         */
        return toResponse(
            refreshment =
                saved,

            deliveredToday =
                deliveredToday + 1,

            deliveredTotal =
                deliveredTotal + 1
        )
    }

    @Transactional
    fun cancel(
        congressCode: UUID,
        refreshmentCode: UUID,
        request: CancelRefreshmentRequest,
        authentication: Authentication
    ): RefreshmentResponse {

        val refreshment =
            refreshmentRepository
                .findByCodeAndCongressCodeForUpdate(
                    refreshmentCode =
                        refreshmentCode,

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "REFRESHMENT_NOT_FOUND",

                    message =
                        "Entrega de refrigerio no encontrada"
                )

        if (
            refreshment.status ==
            RefreshmentStatus.CANCELLED
        ) {
            throw ConflictException(
                errorCode =
                    "REFRESHMENT_ALREADY_CANCELLED",

                message =
                    "La entrega de refrigerio ya se encuentra cancelada"
            )
        }

        refreshment.status =
            RefreshmentStatus.CANCELLED

        refreshment.cancelledAt =
            Instant.now()

        refreshment.cancelledByUserId =
            getCurrentInternalUserId(
                authentication
            )

        refreshment.cancellationReason =
            normalizeOptionalText(
                request.reason
            )

        val saved =
            refreshmentRepository.save(
                refreshment
            )

        /*
         * Calculamos nuevamente los contadores.
         * Como ahora es CANCELLED ya no se contabiliza.
         */
        return toResponseWithCurrentConsumption(
            saved
        )
    }

    @Transactional(readOnly = true)
    fun findByCode(
        congressCode: UUID,
        refreshmentCode: UUID
    ): RefreshmentResponse {

        val refreshment =
            refreshmentRepository
                .findByCodeAndCongressCodeWithDetails(
                    refreshmentCode =
                        refreshmentCode,

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "REFRESHMENT_NOT_FOUND",

                    message =
                        "Entrega de refrigerio no encontrada"
                )

        return toResponseWithCurrentConsumption(
            refreshment
        )
    }

    @Transactional(readOnly = true)
    fun search(
        congressCode: UUID,
        status: RefreshmentStatus?,
        page: Int,
        size: Int
    ): PageResponse<RefreshmentResponse> {

        val pageable =
            PageRequest.of(
                page,
                size,
                Sort.by(
                    Sort.Direction.DESC,
                    "deliveredAt"
                )
            )

        val result =
            refreshmentRepository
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
                    toResponseWithCurrentConsumption(
                        it
                    )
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

    private fun validateParticipantCongress(
        participantCongress:
        ParticipantCongressJpaEntity
    ) {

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
                    "El participante no está habilitado para recibir refrigerios"
            )
        }

        if (!participantCongress.participant.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "PARTICIPANT_INACTIVE",

                message =
                    "El participante se encuentra inactivo"
            )
        }

        if (!participantCongress.participant.person.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "PERSON_INACTIVE",

                message =
                    "La persona asociada se encuentra inactiva"
            )
        }

        if (!participantCongress.congress.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "CONGRESS_INACTIVE",

                message =
                    "El congreso se encuentra inactivo"
            )
        }
    }

    private fun toResponseWithCurrentConsumption(
        refreshment:
        RefreshmentJpaEntity
    ): RefreshmentResponse {

        val participantCongress =
            refreshment.participantCongress

        val participantCongressId =
            requireNotNull(
                participantCongress.id
            )

        val today =
            LocalDate.now(
                CONGRESS_ZONE
            )

        val start =
            today
                .atStartOfDay(CONGRESS_ZONE)
                .toInstant()

        val end =
            today
                .plusDays(1)
                .atStartOfDay(CONGRESS_ZONE)
                .toInstant()

        val deliveredToday =
            refreshmentRepository
                .countByParticipantCongressIdAndStatusAndDeliveredAtGreaterThanEqualAndDeliveredAtLessThan(
                    participantCongressId =
                        participantCongressId,

                    status =
                        RefreshmentStatus.DELIVERED,

                    start =
                        start,

                    end =
                        end
                )

        val deliveredTotal =
            refreshmentRepository
                .countByParticipantCongressIdAndStatus(
                    participantCongressId =
                        participantCongressId,

                    status =
                        RefreshmentStatus.DELIVERED
                )

        return toResponse(
            refreshment =
                refreshment,

            deliveredToday =
                deliveredToday,

            deliveredTotal =
                deliveredTotal
        )
    }

    private fun toResponse(
        refreshment:
        RefreshmentJpaEntity,

        deliveredToday: Long,

        deliveredTotal: Long
    ): RefreshmentResponse {

        val participantCongress =
            refreshment.participantCongress

        val participant =
            participantCongress.participant

        val person =
            participant.person

        val congress =
            participantCongress.congress

        val fullName =
            listOfNotNull(
                person.names,
                person.paternalSurname,
                person.maternalSurname
            )
                .joinToString(" ")

        return RefreshmentResponse(
            code =
                refreshment.code,

            status =
                refreshment.status,

            deliveredAt =
                refreshment.deliveredAt,

            cancelledAt =
                refreshment.cancelledAt,

            cancellationReason =
                refreshment.cancellationReason,

            participant =
                RefreshmentResponse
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

            consumption =
                RefreshmentResponse
                    .ConsumptionSummary(
                        deliveredToday =
                            deliveredToday,

                        dailyLimit =
                            congress.dailyRefreshmentLimit,

                        deliveredTotal =
                            deliveredTotal,

                        totalLimit =
                            congress.maxRefreshmentsAllowed
                    )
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
}