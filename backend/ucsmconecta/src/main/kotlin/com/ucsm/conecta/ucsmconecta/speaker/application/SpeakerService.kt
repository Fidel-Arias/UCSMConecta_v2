package com.ucsm.conecta.ucsmconecta.speaker.application

import com.ucsm.conecta.ucsmconecta.academic.academicdegree.infraestructure.persistence.AcademicDegreeJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import com.ucsm.conecta.ucsmconecta.shared.exception.BusinessRuleException
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.shared.security.authorization.AuthenticatedUserResolver
import com.ucsm.conecta.ucsmconecta.shared.util.UuidV7Generator
import com.ucsm.conecta.ucsmconecta.speaker.api.dto.CreateSpeakerRequest
import com.ucsm.conecta.ucsmconecta.speaker.api.dto.SpeakerResponse
import com.ucsm.conecta.ucsmconecta.speaker.api.dto.UpdateSpeakerRequest
import com.ucsm.conecta.ucsmconecta.speaker.infraestructure.persistence.SpeakerJpaEntity
import com.ucsm.conecta.ucsmconecta.speaker.infraestructure.persistence.SpeakerJpaRepository
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.Locale
import java.util.UUID

@Service
class SpeakerService(

    private val speakerRepository:
    SpeakerJpaRepository,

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
        request: CreateSpeakerRequest,
        authentication: Authentication
    ): SpeakerResponse {

        val academicDegree =
            request.academicDegreeCode?.let { code ->

                val degree =
                    academicDegreeRepository
                        .findByCode(code)
                        ?: throw ResourceNotFoundException(
                            errorCode =
                                "ACADEMIC_DEGREE_NOT_FOUND",

                            message =
                                "Grado académico no encontrado"
                        )

                if (!degree.isActive) {
                    throw BusinessRuleException(
                        errorCode =
                            "ACADEMIC_DEGREE_INACTIVE",

                        message =
                            "El grado académico está inactivo"
                    )
                }

                degree
            }

        val currentUserId =
            getCurrentInternalUserId(
                authentication
            )

        val speaker =
            SpeakerJpaEntity(
                code =
                    uuidV7Generator.generate(),

                names =
                    normalizeRequiredText(
                        request.names
                    ),

                paternalSurname =
                    normalizeRequiredText(
                        request.paternalSurname
                    ),

                maternalSurname =
                    normalizeOptionalText(
                        request.maternalSurname
                    ),

                academicDegree =
                    academicDegree,

                biography =
                    normalizeOptionalText(
                        request.biography
                    ),

                isActive =
                    true
            )

        speaker.createdByUserId =
            currentUserId

        speaker.updatedByUserId =
            currentUserId

        return toResponse(
            speakerRepository.save(
                speaker
            )
        )
    }

    @Transactional(readOnly = true)
    fun findByCode(
        code: UUID
    ): SpeakerResponse {

        val speaker =
            speakerRepository
                .findByCodeWithAcademicDegree(
                    code
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "SPEAKER_NOT_FOUND",

                    message =
                        "Ponente no encontrado"
                )

        return toResponse(speaker)
    }

    @Transactional(readOnly = true)
    fun search(
        search: String?,
        active: Boolean?,
        page: Int,
        size: Int
    ): PageResponse<SpeakerResponse> {

        val normalizedSearch =
            search
                ?.trim()
                ?.takeIf {
                    it.isNotBlank()
                }
                ?.lowercase(Locale.ROOT)

        val pageable =
            PageRequest.of(
                page,
                size,
                Sort.by(
                    Sort.Direction.ASC,
                    "paternalSurname"
                )
                    .and(
                        Sort.by(
                            Sort.Direction.ASC,
                            "names"
                        )
                    )
            )

        val result =
            if (normalizedSearch == null) {

                speakerRepository
                    .searchWithoutText(
                        active,
                        pageable
                    )

            } else {

                speakerRepository
                    .searchWithText(
                        normalizedSearch,
                        active,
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
        code: UUID,
        request: UpdateSpeakerRequest,
        authentication: Authentication
    ): SpeakerResponse {

        val speaker =
            speakerRepository
                .findByCodeWithAcademicDegree(
                    code
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "SPEAKER_NOT_FOUND",

                    message =
                        "Ponente no encontrado"
                )

        request.names?.let {
            speaker.names =
                normalizeRequiredText(it)
        }

        request.paternalSurname?.let {
            speaker.paternalSurname =
                normalizeRequiredText(it)
        }

        request.maternalSurname?.let {
            speaker.maternalSurname =
                normalizeOptionalText(it)
        }

        request.academicDegreeCode?.let { degreeCode ->

            val degree =
                academicDegreeRepository
                    .findByCode(degreeCode)
                    ?: throw ResourceNotFoundException(
                        errorCode =
                            "ACADEMIC_DEGREE_NOT_FOUND",

                        message =
                            "Grado académico no encontrado"
                    )

            if (!degree.isActive) {
                throw BusinessRuleException(
                    errorCode =
                        "ACADEMIC_DEGREE_INACTIVE",

                    message =
                        "El grado académico está inactivo"
                )
            }

            speaker.academicDegree =
                degree
        }

        request.biography?.let {
            speaker.biography =
                normalizeOptionalText(it)
        }

        request.isActive?.let {
            speaker.isActive = it
        }

        speaker.updatedByUserId =
            getCurrentInternalUserId(
                authentication
            )

        return toResponse(
            speakerRepository.save(
                speaker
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
        speaker: SpeakerJpaEntity
    ): SpeakerResponse {

        val fullName =
            listOfNotNull(
                speaker.names,
                speaker.paternalSurname,
                speaker.maternalSurname
            )
                .joinToString(" ")

        return SpeakerResponse(
            code =
                speaker.code,

            names =
                speaker.names,

            paternalSurname =
                speaker.paternalSurname,

            maternalSurname =
                speaker.maternalSurname,

            fullName =
                fullName,

            academicDegree =
                speaker.academicDegree
                    ?.let {
                        SpeakerResponse
                            .AcademicDegreeSummary(
                                code =
                                    it.code,

                                degreeKey =
                                    it.degreeKey,

                                description =
                                    it.description
                            )
                    },

            biography =
                speaker.biography,

            isActive =
                speaker.isActive,

            createdAt =
                speaker.createdAt,

            updatedAt =
                speaker.updatedAt
        )
    }
}