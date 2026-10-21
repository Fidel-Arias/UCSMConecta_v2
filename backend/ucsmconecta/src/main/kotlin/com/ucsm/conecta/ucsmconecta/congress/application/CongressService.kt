package com.ucsm.conecta.ucsmconecta.congress.application

import com.ucsm.conecta.ucsmconecta.academic.professionalschool.infraestructure.persistence.ProfessionalSchoolJpaRepository
import com.ucsm.conecta.ucsmconecta.congress.api.dto.CreateCongressRequest
import com.ucsm.conecta.ucsmconecta.congress.api.dto.CongressResponse
import com.ucsm.conecta.ucsmconecta.congress.api.dto.UpdateCongressRequest
import com.ucsm.conecta.ucsmconecta.shared.exception.BusinessRuleException
import com.ucsm.conecta.ucsmconecta.shared.exception.ConflictException
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence.CongressJpaEntity
import com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence.CongressJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.security.authorization.AuthenticatedUserResolver
import com.ucsm.conecta.ucsmconecta.shared.util.UuidV7Generator
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

import com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence.CongressUserRoleJpaRepository
import org.springframework.security.core.context.SecurityContextHolder

@Service
class CongressService(

    private val congressRepository:
    CongressJpaRepository,

    private val professionalSchoolRepository:
    ProfessionalSchoolJpaRepository,

    private val userAccountRepository:
    UserAccountJpaRepository,

    private val congressUserRoleRepository:
    CongressUserRoleJpaRepository,

    private val authenticatedUserResolver:
    AuthenticatedUserResolver,

    private val uuidV7Generator:
    UuidV7Generator
) {

    @Transactional
    fun create(
        request: CreateCongressRequest,
        authentication: Authentication
    ): CongressResponse {

        validateDates(
            request.startDate,
            request.endDate
        )

        validateRefreshmentLimits(
            request.dailyRefreshmentLimit,
            request.maxRefreshmentsAllowed
        )

        val acronym =
            request.acronym
                .trim()
                .uppercase()

        if (
            congressRepository
                .existsByAcronymIgnoreCase(acronym)
        ) {
            throw ConflictException(
                errorCode =
                    "CONGRESS_ACRONYM_ALREADY_EXISTS",

                message =
                    "Ya existe un congreso con ese acrónimo"
            )
        }

        val professionalSchool =
            professionalSchoolRepository
                .findByCode(
                    request.professionalSchoolCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PROFESSIONAL_SCHOOL_NOT_FOUND",

                    message =
                        "Escuela profesional no encontrada"
                )

        if (!professionalSchool.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "PROFESSIONAL_SCHOOL_INACTIVE",

                message =
                    "La escuela profesional no está activa"
            )
        }

        val currentUserId =
            getCurrentInternalUserId(
                authentication
            )

        val congress =
            CongressJpaEntity(
                code =
                    uuidV7Generator.generate(),

                acronym =
                    acronym,

                name =
                    request.name.trim(),

                startDate =
                    request.startDate,

                endDate =
                    request.endDate,

                minAttendanceRequired =
                    request.minAttendanceRequired,

                maxRefreshmentsAllowed =
                    request.maxRefreshmentsAllowed,

                dailyRefreshmentLimit =
                    request.dailyRefreshmentLimit,

                professionalSchool =
                    professionalSchool,

                isActive =
                    true
            )

        congress.createdByUserId =
            currentUserId

        congress.updatedByUserId =
            currentUserId

        val saved =
            congressRepository.save(
                congress
            )

        return toResponse(saved)
    }

    @Transactional(readOnly = true)
    fun findByCode(
        code: UUID
    ): CongressResponse {

        val congress =
            congressRepository
                .findByCodeWithProfessionalSchool(
                    code
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "CONGRESS_NOT_FOUND",

                    message =
                        "Congreso no encontrado"
                )

        return toResponse(
            congress
        )
    }

    @Transactional(readOnly = true)
    fun findAll(): List<CongressResponse> {
        val authentication = SecurityContextHolder.getContext().authentication
        val isSuperAdmin = authentication != null && authentication.authorities.any {
            it.authority == "ROLE_SUPER_ADMIN" || it.authority == "SUPER_ADMIN"
        }

        if (isSuperAdmin) {
            return congressRepository
                .findAllWithProfessionalSchool()
                .map { toResponse(it) }
        }

        if (authentication != null && authentication.isAuthenticated) {
            val userCode = try {
                authenticatedUserResolver.getUserCode(authentication)
            } catch (ex: Exception) {
                null
            }

            if (userCode != null) {
                val userAccount = userAccountRepository.findByCode(userCode)
                if (userAccount != null) {
                    val userId = requireNotNull(userAccount.id)
                    val assignedRoles = congressUserRoleRepository.findActiveByUserId(userId)
                    if (assignedRoles.isNotEmpty()) {
                        val assignedCongressIds = assignedRoles.map { it.congress.id }.toSet()
                        return congressRepository
                            .findAllWithProfessionalSchool()
                            .filter { assignedCongressIds.contains(it.id) }
                            .map { toResponse(it) }
                    }
                }
            }
        }

        return congressRepository
            .findAllWithProfessionalSchool()
            .map { toResponse(it) }
    }

    @Transactional
    fun update(
        code: UUID,
        request: UpdateCongressRequest,
        authentication: Authentication
    ): CongressResponse {

        val congress =
            congressRepository
                .findByCodeWithProfessionalSchool(
                    code
                )
                ?: throw IllegalArgumentException(
                    "Congreso no encontrado"
                )

        val newStartDate =
            request.startDate
                ?: congress.startDate

        val newEndDate =
            request.endDate
                ?: congress.endDate

        validateDates(
            newStartDate,
            newEndDate
        )

        val newDailyLimit =
            request.dailyRefreshmentLimit
                ?: congress.dailyRefreshmentLimit

        val newMaximum =
            request.maxRefreshmentsAllowed
                ?: congress.maxRefreshmentsAllowed

        validateRefreshmentLimits(
            newDailyLimit,
            newMaximum
        )

        request.acronym?.let {

            val normalized =
                it.trim().uppercase()

            if (
                !normalized.equals(
                    congress.acronym,
                    ignoreCase = true
                ) &&
                congressRepository
                    .existsByAcronymIgnoreCase(
                        normalized
                    )
            ) {
                throw IllegalStateException(
                    "Ya existe un congreso con ese acrónimo"
                )
            }

            congress.acronym =
                normalized
        }

        request.name?.let {
            congress.name =
                it.trim()
        }

        congress.startDate =
            newStartDate

        congress.endDate =
            newEndDate

        request.minAttendanceRequired
            ?.let {
                congress.minAttendanceRequired =
                    it
            }

        congress.maxRefreshmentsAllowed =
            newMaximum

        congress.dailyRefreshmentLimit =
            newDailyLimit

        request.isActive?.let {
            congress.isActive =
                it
        }

        request.professionalSchoolCode
            ?.let { schoolCode ->

                val school =
                    professionalSchoolRepository
                        .findByCode(
                            schoolCode
                        )
                        ?: throw IllegalArgumentException(
                            "Escuela profesional no encontrada"
                        )

                if (!school.isActive) {
                    throw IllegalStateException(
                        "La escuela profesional no está activa"
                    )
                }

                congress.professionalSchool =
                    school
            }

        congress.updatedByUserId =
            getCurrentInternalUserId(
                authentication
            )

        return toResponse(
            congressRepository.save(
                congress
            )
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
                ?: throw IllegalStateException(
                    "Usuario autenticado no encontrado"
                )

        return requireNotNull(
            user.id
        )
    }

    private fun validateDates(
        startDate: java.time.LocalDate,
        endDate: java.time.LocalDate
    ) {

        if (
            endDate.isBefore(startDate)
        ) {
            throw BusinessRuleException(
                errorCode =
                    "INVALID_CONGRESS_DATE_RANGE",

                message =
                    "La fecha de fin no puede ser anterior a la fecha de inicio"
            )
        }
    }

    private fun validateRefreshmentLimits(
        dailyLimit: Int,
        maximumAllowed: Int
    ) {

        if (
            dailyLimit > maximumAllowed
        ) {
            throw BusinessRuleException(
                errorCode =
                    "INVALID_REFRESHMENT_LIMIT",

                message =
                    "El límite diario de refrigerios no puede superar el máximo permitido"
            )
        }
    }

    private fun toResponse(
        congress: CongressJpaEntity
    ): CongressResponse {

        val school =
            congress.professionalSchool

        return CongressResponse(
            code =
                congress.code,

            acronym =
                congress.acronym,

            name =
                congress.name,

            startDate =
                congress.startDate,

            endDate =
                congress.endDate,

            minAttendanceRequired =
                congress.minAttendanceRequired,

            maxRefreshmentsAllowed =
                congress.maxRefreshmentsAllowed,

            dailyRefreshmentLimit =
                congress.dailyRefreshmentLimit,

            isActive =
                congress.isActive,

            professionalSchool =
                CongressResponse
                    .ProfessionalSchoolSummary(
                        code =
                            school.code,

                        schoolKey =
                            school.schoolKey,

                        name =
                            school.name
                    ),

            createdAt =
                congress.createdAt,

            updatedAt =
                congress.updatedAt
        )
    }
}