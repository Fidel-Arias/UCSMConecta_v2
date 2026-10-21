package com.ucsm.conecta.ucsmconecta.academic.academicdegree.application

import com.ucsm.conecta.ucsmconecta.academic.academicdegree.api.dto.AcademicDegreeResponse
import com.ucsm.conecta.ucsmconecta.academic.academicdegree.api.dto.CreateAcademicDegreeRequest
import com.ucsm.conecta.ucsmconecta.academic.academicdegree.api.dto.UpdateAcademicDegreeRequest
import com.ucsm.conecta.ucsmconecta.academic.academicdegree.infraestructure.persistence.AcademicDegreeJpaEntity
import com.ucsm.conecta.ucsmconecta.academic.academicdegree.infraestructure.persistence.AcademicDegreeJpaRepository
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
import java.util.Locale
import java.util.UUID

@Service
class AcademicDegreeService(

    private val academicDegreeRepository:
    AcademicDegreeJpaRepository,

    private val userAccountRepository:
    UserAccountJpaRepository,

    private val authenticatedUserResolver:
    AuthenticatedUserResolver,

    private val uuidV7Generator:
    UuidV7Generator
) {

    @Transactional
    fun create(
        request: CreateAcademicDegreeRequest,
        authentication: Authentication
    ): AcademicDegreeResponse {

        val degreeKey =
            normalizeDegreeKey(
                request.degreeKey
            )

        if (
            academicDegreeRepository
                .existsByDegreeKeyIgnoreCase(
                    degreeKey
                )
        ) {
            throw ConflictException(
                errorCode =
                    "ACADEMIC_DEGREE_KEY_ALREADY_EXISTS",

                message =
                    "Ya existe un grado académico con esa clave"
            )
        }

        val currentUserId =
            getCurrentInternalUserId(
                authentication
            )

        val entity =
            AcademicDegreeJpaEntity(
                code =
                    uuidV7Generator.generate(),

                degreeKey =
                    degreeKey,

                description =
                    request.description.trim(),

                isActive =
                    true
            )

        entity.createdByUserId =
            currentUserId

        entity.updatedByUserId =
            currentUserId

        return toResponse(
            academicDegreeRepository
                .save(entity)
        )
    }

    @Transactional(readOnly = true)
    fun findByCode(
        code: UUID
    ): AcademicDegreeResponse {

        val academicDegree =
            academicDegreeRepository
                .findByCode(code)
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "ACADEMIC_DEGREE_NOT_FOUND",

                    message =
                        "Grado académico no encontrado"
                )

        return toResponse(
            academicDegree
        )
    }

    @Transactional(readOnly = true)
    fun search(
        search: String?,
        active: Boolean?,
        page: Int,
        size: Int
    ): PageResponse<AcademicDegreeResponse> {

        val normalizedSearch =
            search
                ?.trim()
                ?.takeIf {
                    it.isNotBlank()
                }
                ?.lowercase(
                    Locale.ROOT
                )

        val pageable =
            PageRequest.of(
                page,
                size,
                Sort.by(
                    Sort.Direction.ASC,
                    "description"
                )
            )

        val result =
            if (normalizedSearch == null) {

                academicDegreeRepository
                    .searchWithoutText(
                        active =
                            active,

                        pageable =
                            pageable
                    )

            } else {

                academicDegreeRepository
                    .searchWithText(
                        search =
                            normalizedSearch,

                        active =
                            active,

                        pageable =
                            pageable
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
        request: UpdateAcademicDegreeRequest,
        authentication: Authentication
    ): AcademicDegreeResponse {

        val academicDegree =
            academicDegreeRepository
                .findByCode(code)
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "ACADEMIC_DEGREE_NOT_FOUND",

                    message =
                        "Grado académico no encontrado"
                )

        request.degreeKey
            ?.let { newDegreeKey ->

                val normalized =
                    normalizeDegreeKey(
                        newDegreeKey
                    )

                if (
                    !normalized.equals(
                        academicDegree.degreeKey,
                        ignoreCase = true
                    )
                    &&
                    academicDegreeRepository
                        .existsByDegreeKeyIgnoreCase(
                            normalized
                        )
                ) {

                    throw ConflictException(
                        errorCode =
                            "ACADEMIC_DEGREE_KEY_ALREADY_EXISTS",

                        message =
                            "Ya existe un grado académico con esa clave"
                    )
                }

                academicDegree.degreeKey =
                    normalized
            }

        request.description
            ?.let {

                academicDegree.description =
                    it.trim()
            }

        request.isActive
            ?.let {

                academicDegree.isActive =
                    it
            }

        academicDegree.updatedByUserId =
            getCurrentInternalUserId(
                authentication
            )

        return toResponse(
            academicDegreeRepository
                .save(
                    academicDegree
                )
        )
    }

    private fun normalizeDegreeKey(
        degreeKey: String
    ): String {

        return degreeKey
            .trim()
            .uppercase(
                Locale.ROOT
            )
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
        academicDegree:
        AcademicDegreeJpaEntity
    ): AcademicDegreeResponse {

        return AcademicDegreeResponse(
            code =
                academicDegree.code,

            degreeKey =
                academicDegree.degreeKey,

            description =
                academicDegree.description,

            isActive =
                academicDegree.isActive,

            createdAt =
                academicDegree.createdAt,

            updatedAt =
                academicDegree.updatedAt
        )
    }
}