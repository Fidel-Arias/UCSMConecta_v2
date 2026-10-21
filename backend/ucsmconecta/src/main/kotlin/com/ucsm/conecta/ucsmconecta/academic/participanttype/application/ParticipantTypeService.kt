package com.ucsm.conecta.ucsmconecta.academic.participanttype.application

import com.ucsm.conecta.ucsmconecta.academic.participanttype.api.dto.CreateParticipantTypeRequest
import com.ucsm.conecta.ucsmconecta.academic.participanttype.api.dto.ParticipantTypeResponse
import com.ucsm.conecta.ucsmconecta.academic.participanttype.api.dto.UpdateParticipantTypeRequest
import com.ucsm.conecta.ucsmconecta.academic.participanttype.infraestructure.persistence.ParticipantTypeJpaEntity
import com.ucsm.conecta.ucsmconecta.academic.participanttype.infraestructure.persistence.ParticipantTypeJpaRepository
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
class ParticipantTypeService(

    private val participantTypeRepository:
    ParticipantTypeJpaRepository,

    private val userAccountRepository:
    UserAccountJpaRepository,

    private val authenticatedUserResolver:
    AuthenticatedUserResolver,

    private val uuidV7Generator:
    UuidV7Generator
) {

    @Transactional
    fun create(
        request: CreateParticipantTypeRequest,
        authentication: Authentication
    ): ParticipantTypeResponse {

        val typeKey =
            normalizeTypeKey(
                request.typeKey
            )

        if (
            participantTypeRepository
                .existsByTypeKeyIgnoreCase(
                    typeKey
                )
        ) {
            throw ConflictException(
                errorCode =
                    "PARTICIPANT_TYPE_KEY_ALREADY_EXISTS",

                message =
                    "Ya existe un tipo de participante con esa clave"
            )
        }

        val currentUserId =
            getCurrentInternalUserId(
                authentication
            )

        val entity =
            ParticipantTypeJpaEntity(
                code =
                    uuidV7Generator.generate(),

                typeKey =
                    typeKey,

                description =
                    request.description
                        .trim(),

                isActive =
                    true
            )

        entity.createdByUserId =
            currentUserId

        entity.updatedByUserId =
            currentUserId

        return toResponse(
            participantTypeRepository
                .save(entity)
        )
    }

    @Transactional(readOnly = true)
    fun findByCode(
        code: UUID
    ): ParticipantTypeResponse {

        val participantType =
            participantTypeRepository
                .findByCode(code)
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PARTICIPANT_TYPE_NOT_FOUND",

                    message =
                        "Tipo de participante no encontrado"
                )

        return toResponse(
            participantType
        )
    }

    @Transactional(readOnly = true)
    fun search(
        search: String?,
        active: Boolean?,
        page: Int,
        size: Int
    ): PageResponse<ParticipantTypeResponse> {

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
            if (
                normalizedSearch == null
            ) {

                participantTypeRepository
                    .searchWithoutText(
                        active =
                            active,

                        pageable =
                            pageable
                    )

            } else {

                participantTypeRepository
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
        request: UpdateParticipantTypeRequest,
        authentication: Authentication
    ): ParticipantTypeResponse {

        val participantType =
            participantTypeRepository
                .findByCode(code)
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PARTICIPANT_TYPE_NOT_FOUND",

                    message =
                        "Tipo de participante no encontrado"
                )

        request.typeKey
            ?.let { newTypeKey ->

                val normalized =
                    normalizeTypeKey(
                        newTypeKey
                    )

                if (
                    !normalized.equals(
                        participantType.typeKey,
                        ignoreCase = true
                    )
                    &&
                    participantTypeRepository
                        .existsByTypeKeyIgnoreCase(
                            normalized
                        )
                ) {

                    throw ConflictException(
                        errorCode =
                            "PARTICIPANT_TYPE_KEY_ALREADY_EXISTS",

                        message =
                            "Ya existe un tipo de participante con esa clave"
                    )
                }

                participantType.typeKey =
                    normalized
            }

        request.description
            ?.let {

                participantType.description =
                    it.trim()
            }

        request.isActive
            ?.let {

                participantType.isActive =
                    it
            }

        participantType.updatedByUserId =
            getCurrentInternalUserId(
                authentication
            )

        return toResponse(
            participantTypeRepository
                .save(
                    participantType
                )
        )
    }

    private fun normalizeTypeKey(
        typeKey: String
    ): String {

        return typeKey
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
        participantType:
        ParticipantTypeJpaEntity
    ): ParticipantTypeResponse {

        return ParticipantTypeResponse(
            code =
                participantType.code,

            typeKey =
                participantType.typeKey,

            description =
                participantType.description,

            isActive =
                participantType.isActive,

            createdAt =
                participantType.createdAt,

            updatedAt =
                participantType.updatedAt,

            id =
                participantType.id
        )
    }
}