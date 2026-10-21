package com.ucsm.conecta.ucsmconecta.presentation.application

import com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence.CongressJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import com.ucsm.conecta.ucsmconecta.presentation.api.dto.CreatePresentationRequest
import com.ucsm.conecta.ucsmconecta.presentation.api.dto.PresentationResponse
import com.ucsm.conecta.ucsmconecta.presentation.api.dto.UpdatePresentationRequest
import com.ucsm.conecta.ucsmconecta.presentation.infraestructure.persistence.PresentationJpaEntity
import com.ucsm.conecta.ucsmconecta.presentation.infraestructure.persistence.PresentationJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import com.ucsm.conecta.ucsmconecta.shared.exception.BusinessRuleException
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
class PresentationService(

    private val presentationRepository:
    PresentationJpaRepository,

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
        request: CreatePresentationRequest,
        authentication: Authentication
    ): PresentationResponse {

        val congress =
            congressRepository
                .findByCodeWithProfessionalSchool(
                    congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "CONGRESS_NOT_FOUND",

                    message =
                        "Congreso no encontrado"
                )

        if (!congress.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "CONGRESS_INACTIVE",

                message =
                    "No se pueden crear presentaciones en un congreso inactivo"
            )
        }

        val currentUserId =
            getCurrentInternalUserId(
                authentication
            )

        val presentation =
            PresentationJpaEntity(
                code =
                    uuidV7Generator.generate(),

                congress =
                    congress,

                title =
                    normalizeRequiredText(
                        request.title
                    ),

                description =
                    normalizeOptionalText(
                        request.description
                    ),

                isActive =
                    true
            )

        presentation.createdByUserId =
            currentUserId

        presentation.updatedByUserId =
            currentUserId

        return toResponse(
            presentationRepository.save(
                presentation
            )
        )
    }

    @Transactional(readOnly = true)
    fun findByCode(
        congressCode: UUID,
        presentationCode: UUID
    ): PresentationResponse {

        val presentation =
            presentationRepository
                .findByCodeAndCongressCode(
                    presentationCode =
                        presentationCode,

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PRESENTATION_NOT_FOUND",

                    message =
                        "Presentación no encontrada"
                )

        return toResponse(
            presentation
        )
    }

    @Transactional(readOnly = true)
    fun search(
        congressCode: UUID,
        search: String?,
        active: Boolean?,
        page: Int,
        size: Int
    ): PageResponse<PresentationResponse> {

        congressRepository
            .findByCodeWithProfessionalSchool(
                congressCode
            )
            ?: throw ResourceNotFoundException(
                errorCode =
                    "CONGRESS_NOT_FOUND",

                message =
                    "Congreso no encontrado"
            )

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
                    "title"
                )
            )

        val result =
            if (normalizedSearch == null) {

                presentationRepository
                    .searchWithoutText(
                        congressCode =
                            congressCode,

                        active =
                            active,

                        pageable =
                            pageable
                    )

            } else {

                presentationRepository
                    .searchWithText(
                        congressCode =
                            congressCode,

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
        presentationCode: UUID,
        request: UpdatePresentationRequest,
        authentication: Authentication
    ): PresentationResponse {

        val presentation =
            presentationRepository
                .findByCodeAndCongressCode(
                    presentationCode =
                        presentationCode,

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PRESENTATION_NOT_FOUND",

                    message =
                        "Presentación no encontrada"
                )

        request.title?.let {
            presentation.title =
                normalizeRequiredText(it)
        }

        request.description?.let {
            presentation.description =
                normalizeOptionalText(it)
        }

        request.isActive?.let {
            presentation.isActive =
                it
        }

        presentation.updatedByUserId =
            getCurrentInternalUserId(
                authentication
            )

        return toResponse(
            presentationRepository.save(
                presentation
            )
        )
    }

    private fun normalizeRequiredText(
        value: String
    ): String {

        return value
            .trim()
            .replace(
                Regex("\\s+"),
                " "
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
                .getUserCode(authentication)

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
        presentation:
        PresentationJpaEntity
    ): PresentationResponse {

        val congress =
            presentation.congress

        return PresentationResponse(
            code =
                presentation.code,

            title =
                presentation.title,

            description =
                presentation.description,

            isActive =
                presentation.isActive,

            congress =
                PresentationResponse
                    .CongressSummary(
                        code =
                            congress.code,

                        acronym =
                            congress.acronym,

                        name =
                            congress.name
                    ),

            createdAt =
                presentation.createdAt,

            updatedAt =
                presentation.updatedAt
        )
    }
}