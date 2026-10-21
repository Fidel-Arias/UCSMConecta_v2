package com.ucsm.conecta.ucsmconecta.academic.professionalschool.application

import com.ucsm.conecta.ucsmconecta.academic.professionalschool.api.dto.CreateProfessionalSchoolRequest
import com.ucsm.conecta.ucsmconecta.academic.professionalschool.api.dto.ProfessionalSchoolResponse
import com.ucsm.conecta.ucsmconecta.academic.professionalschool.api.dto.UpdateProfessionalSchoolRequest
import com.ucsm.conecta.ucsmconecta.academic.professionalschool.infraestructure.persistence.ProfessionalSchoolJpaEntity
import com.ucsm.conecta.ucsmconecta.academic.professionalschool.infraestructure.persistence.ProfessionalSchoolJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import com.ucsm.conecta.ucsmconecta.shared.exception.ConflictException
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.shared.security.authorization.AuthenticatedUserResolver
import com.ucsm.conecta.ucsmconecta.shared.util.UuidV7Generator
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID
import java.util.Locale

@Service
class ProfessionalSchoolService(

    private val professionalSchoolRepository:
    ProfessionalSchoolJpaRepository,

    private val userAccountRepository:
    UserAccountJpaRepository,

    private val authenticatedUserResolver:
    AuthenticatedUserResolver,

    private val uuidV7Generator:
    UuidV7Generator
) {

    @Transactional
    fun create(
        request: CreateProfessionalSchoolRequest,
        authentication: Authentication
    ): ProfessionalSchoolResponse {

        val schoolKey =
            normalizeSchoolKey(
                request.schoolKey
            )

        if (
            professionalSchoolRepository
                .existsBySchoolKeyIgnoreCase(
                    schoolKey
                )
        ) {
            throw ConflictException(
                errorCode =
                    "PROFESSIONAL_SCHOOL_KEY_ALREADY_EXISTS",

                message =
                    "Ya existe una escuela profesional con esa clave"
            )
        }

        val currentUserId =
            getCurrentInternalUserId(
                authentication
            )

        val entity =
            ProfessionalSchoolJpaEntity(
                code =
                    uuidV7Generator.generate(),

                schoolKey =
                    schoolKey,

                name =
                    request.name
                        .trim(),

                isActive =
                    true
            )

        entity.createdByUserId =
            currentUserId

        entity.updatedByUserId =
            currentUserId

        return toResponse(
            professionalSchoolRepository
                .save(entity)
        )
    }

    @Transactional(readOnly = true)
    fun findByCode(
        code: UUID
    ): ProfessionalSchoolResponse {

        val school =
            professionalSchoolRepository
                .findByCode(code)
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PROFESSIONAL_SCHOOL_NOT_FOUND",

                    message =
                        "Escuela profesional no encontrada"
                )

        return toResponse(
            school
        )
    }

    @Transactional(readOnly = true)
    fun search(
        search: String?,
        active: Boolean?,
        page: Int,
        size: Int
    ): PageResponse<ProfessionalSchoolResponse> {

        val normalizedSearch =
            search
                ?.trim()
                ?.takeIf {
                    it.isNotBlank()
                }
                ?.lowercase(java.util.Locale.ROOT)

        val pageable =
            PageRequest.of(
                page,
                size,
                Sort.by(
                    Sort.Direction.ASC,
                    "name"
                )
            )

        val result =
            if (normalizedSearch == null) {

                professionalSchoolRepository
                    .searchWithoutText(
                        active = active,
                        pageable = pageable
                    )

            } else {

                professionalSchoolRepository
                    .searchWithText(
                        search = normalizedSearch,
                        active = active,
                        pageable = pageable
                    )
            }

        return PageResponse(
            content =
                result.content
                    .map {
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
        code: UUID,
        request: UpdateProfessionalSchoolRequest,
        authentication: Authentication
    ): ProfessionalSchoolResponse {

        val school =
            professionalSchoolRepository
                .findByCode(code)
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PROFESSIONAL_SCHOOL_NOT_FOUND",

                    message =
                        "Escuela profesional no encontrada"
                )

        request.schoolKey
            ?.let { newKey ->

                val normalized =
                    normalizeSchoolKey(
                        newKey
                    )

                if (
                    !normalized.equals(
                        school.schoolKey,
                        ignoreCase = true
                    ) &&
                    professionalSchoolRepository
                        .existsBySchoolKeyIgnoreCase(
                            normalized
                        )
                ) {
                    throw ConflictException(
                        errorCode =
                            "PROFESSIONAL_SCHOOL_KEY_ALREADY_EXISTS",

                        message =
                            "Ya existe una escuela profesional con esa clave"
                    )
                }

                school.schoolKey =
                    normalized
            }

        request.name
            ?.let {
                school.name =
                    it.trim()
            }

        request.isActive
            ?.let {
                school.isActive =
                    it
            }

        school.updatedByUserId =
            getCurrentInternalUserId(
                authentication
            )

        return toResponse(
            professionalSchoolRepository
                .save(school)
        )
    }

    private fun normalizeSchoolKey(
        schoolKey: String
    ): String {

        return schoolKey
            .trim()
            .uppercase()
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

    private fun toResponse(
        school:
        ProfessionalSchoolJpaEntity
    ): ProfessionalSchoolResponse {

        return ProfessionalSchoolResponse(
            code =
                school.code,

            schoolKey =
                school.schoolKey,

            name =
                school.name,

            isActive =
                school.isActive,

            createdAt =
                school.createdAt,

            updatedAt =
                school.updatedAt
        )
    }
}