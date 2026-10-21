package com.ucsm.conecta.ucsmconecta.location.application

import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import com.ucsm.conecta.ucsmconecta.location.api.dto.CreateLocationRequest
import com.ucsm.conecta.ucsmconecta.location.api.dto.LocationResponse
import com.ucsm.conecta.ucsmconecta.location.api.dto.UpdateLocationRequest
import com.ucsm.conecta.ucsmconecta.location.infraestructure.persistence.LocationJpaEntity
import com.ucsm.conecta.ucsmconecta.location.infraestructure.persistence.LocationJpaRepository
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
class LocationService(

    private val locationRepository:
    LocationJpaRepository,

    private val userAccountRepository:
    UserAccountJpaRepository,

    private val authenticatedUserResolver:
    AuthenticatedUserResolver,

    private val uuidV7Generator:
    UuidV7Generator
) {

    @Transactional
    fun create(
        request: CreateLocationRequest,
        authentication: Authentication
    ): LocationResponse {

        validateCapacity(
            request.capacity
        )

        val currentUserId =
            getCurrentInternalUserId(
                authentication
            )

        val location =
            LocationJpaEntity(
                code =
                    uuidV7Generator.generate(),

                name =
                    normalizeRequiredText(
                        request.name
                    ),

                description =
                    normalizeOptionalText(
                        request.description
                    ),

                capacity =
                    request.capacity,

                isActive =
                    true
            )

        location.createdByUserId =
            currentUserId

        location.updatedByUserId =
            currentUserId

        return toResponse(
            locationRepository.save(
                location
            )
        )
    }

    @Transactional(readOnly = true)
    fun findByCode(
        code: UUID
    ): LocationResponse {

        val location =
            locationRepository
                .findByCode(code)
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "LOCATION_NOT_FOUND",

                    message =
                        "Ubicación no encontrada"
                )

        return toResponse(location)
    }

    @Transactional(readOnly = true)
    fun search(
        search: String?,
        active: Boolean?,
        page: Int,
        size: Int
    ): PageResponse<LocationResponse> {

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
                    "name"
                )
            )

        val effectiveActive = active ?: true

        val result =
            if (normalizedSearch == null) {

                locationRepository
                    .searchWithoutText(
                        active = effectiveActive,
                        pageable = pageable
                    )

            } else {

                locationRepository
                    .searchWithText(
                        search = normalizedSearch,
                        active = effectiveActive,
                        pageable = pageable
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
        request: UpdateLocationRequest,
        authentication: Authentication
    ): LocationResponse {

        val location =
            locationRepository
                .findByCode(code)
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "LOCATION_NOT_FOUND",

                    message =
                        "Ubicación no encontrada"
                )

        request.name?.let {
            location.name =
                normalizeRequiredText(it)
        }

        request.description?.let {
            location.description =
                normalizeOptionalText(it)
        }

        request.capacity?.let {

            validateCapacity(it)

            location.capacity =
                it
        }

        request.isActive?.let {
            location.isActive =
                it
        }

        location.updatedByUserId =
            getCurrentInternalUserId(
                authentication
            )

        return toResponse(
            locationRepository.save(
                location
            )
        )
    }

    private fun validateCapacity(
        capacity: Int?
    ) {

        if (
            capacity != null &&
            capacity <= 0
        ) {
            throw BusinessRuleException(
                errorCode =
                    "INVALID_LOCATION_CAPACITY",

                message =
                    "La capacidad debe ser mayor que cero"
            )
        }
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
        location: LocationJpaEntity
    ): LocationResponse {

        return LocationResponse(
            id =
                location.id,

            code =
                location.code,

            name =
                location.name,

            description =
                location.description,

            capacity =
                location.capacity,

            isActive =
                location.isActive,

            createdAt =
                location.createdAt,

            updatedAt =
                location.updatedAt
        )
    }
}