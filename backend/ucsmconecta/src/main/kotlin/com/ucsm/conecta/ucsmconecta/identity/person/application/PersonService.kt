package com.ucsm.conecta.ucsmconecta.identity.person.application

import com.ucsm.conecta.ucsmconecta.identity.person.api.dto.CreatePersonRequest
import com.ucsm.conecta.ucsmconecta.identity.person.api.dto.PersonResponse
import com.ucsm.conecta.ucsmconecta.identity.person.api.dto.UpdatePersonRequest
import com.ucsm.conecta.ucsmconecta.identity.person.infraestructure.persistence.PersonJpaEntity
import com.ucsm.conecta.ucsmconecta.identity.person.infraestructure.persistence.PersonJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence.RoleJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence.UserRoleJpaEntity
import com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence.UserRoleJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaEntity
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import com.ucsm.conecta.ucsmconecta.shared.exception.ConflictException
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.shared.security.authorization.AuthenticatedUserResolver
import com.ucsm.conecta.ucsmconecta.shared.util.UuidV7Generator
import org.springframework.data.domain.PageRequest
import org.springframework.security.core.Authentication
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.Locale
import java.util.UUID

@Service
class PersonService(

    private val personRepository:
    PersonJpaRepository,

    private val userAccountRepository:
    UserAccountJpaRepository,

    private val roleRepository:
    RoleJpaRepository,

    private val userRoleRepository:
    UserRoleJpaRepository,

    private val passwordEncoder:
    PasswordEncoder,

    private val authenticatedUserResolver:
    AuthenticatedUserResolver,

    private val uuidV7Generator:
    UuidV7Generator
) {

    @Transactional
    fun create(
        request: CreatePersonRequest,
        authentication: Authentication
    ): PersonResponse {

        val documentNumber =
            normalizeDocumentNumber(
                request.documentNumber
            )

        if (
            personRepository
                .existsByDocumentNumber(
                    documentNumber
                )
        ) {
            throw ConflictException(
                errorCode =
                    "PERSON_DOCUMENT_ALREADY_EXISTS",

                message =
                    "Ya existe una persona con ese número de documento"
            )
        }

        val email =
            normalizeEmail(
                request.email
            )

        if (
            email != null &&
            personRepository
                .existsByEmailIgnoreCase(
                    email
                )
        ) {
            throw ConflictException(
                errorCode =
                    "PERSON_EMAIL_ALREADY_EXISTS",

                message =
                    "Ya existe una persona con ese correo electrónico"
            )
        }

        val currentUserId =
            getCurrentInternalUserId(
                authentication
            )

        val person =
            PersonJpaEntity(
                code =
                    uuidV7Generator.generate(),

                names =
                    normalizeName(
                        request.names
                    ),

                paternalSurname =
                    normalizeName(
                        request.paternalSurname
                    ),

                maternalSurname =
                    normalizeOptionalName(
                        request.maternalSurname
                    ),

                documentNumber =
                    documentNumber,

                email =
                    email,

                isActive =
                    true
            )

        person.createdByUserId =
            currentUserId

        person.updatedByUserId =
            currentUserId

        val savedPerson = personRepository.save(person)

        // Crear UserAccount para acceso de la persona/participante a la App Móvil
        val rawPassword = request.password?.takeIf { it.isNotBlank() } ?: savedPerson.documentNumber
        val userAccount = UserAccountJpaEntity(
            code = uuidV7Generator.generate(),
            person = savedPerson,
            passwordHash = passwordEncoder.encode(rawPassword)!!,
            isActive = true
        )
        userAccount.createdByUserId = currentUserId
        userAccount.updatedByUserId = currentUserId
        val savedUserAccount = userAccountRepository.save(userAccount)

        // Asignar rol PARTICIPANT si existe en BD
        val participantRole = roleRepository.findByRoleKey("ROLE_PARTICIPANT")
            ?: roleRepository.findByRoleKey("PARTICIPANT")
        if (participantRole != null) {
            userRoleRepository.save(
                UserRoleJpaEntity(
                    user = savedUserAccount,
                    role = participantRole
                )
            )
        }

        return toResponse(savedPerson)
    }

    @Transactional(readOnly = true)
    fun findByCode(
        code: UUID
    ): PersonResponse {

        return toResponse(
            findEntityByCode(code)
        )
    }

    @Transactional(readOnly = true)
    fun findByDocumentNumber(
        documentNumber: String
    ): PersonResponse {

        val normalized =
            normalizeDocumentNumber(
                documentNumber
            )

        val person =
            personRepository
                .findByDocumentNumber(
                    normalized
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PERSON_NOT_FOUND",

                    message =
                        "Persona no encontrada"
                )

        return toResponse(person)
    }

    @Transactional(readOnly = true)
    fun search(
        search: String?,
        active: Boolean?,
        page: Int,
        size: Int
    ): PageResponse<PersonResponse> {

        val normalizedSearch =
            search
                ?.trim()
                ?.takeIf {
                    it.isNotBlank()
                }

        val pageable =
            PageRequest.of(
                page,
                size
            )

        val result =
            if (normalizedSearch == null) {

                personRepository
                    .searchWithoutText(
                        active =
                            active,

                        pageable =
                            pageable
                    )

            } else {

                personRepository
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
        request: UpdatePersonRequest,
        authentication: Authentication
    ): PersonResponse {

        val person =
            findEntityByCode(code)

        request.documentNumber
            ?.let { document ->

                val normalized =
                    normalizeDocumentNumber(
                        document
                    )

                if (
                    normalized != person.documentNumber
                    &&
                    personRepository
                        .existsByDocumentNumber(
                            normalized
                        )
                ) {
                    throw ConflictException(
                        errorCode =
                            "PERSON_DOCUMENT_ALREADY_EXISTS",

                        message =
                            "Ya existe una persona con ese número de documento"
                    )
                }

                person.documentNumber =
                    normalized
            }

        request.email
            ?.let { emailValue ->

                val normalized =
                    normalizeEmail(
                        emailValue
                    )

                if (
                    normalized != null &&
                    !normalized.equals(
                        person.email,
                        ignoreCase = true
                    )
                    &&
                    personRepository
                        .existsByEmailIgnoreCase(
                            normalized
                        )
                ) {
                    throw ConflictException(
                        errorCode =
                            "PERSON_EMAIL_ALREADY_EXISTS",

                        message =
                            "Ya existe una persona con ese correo electrónico"
                    )
                }

                person.email =
                    normalized
            }

        request.names
            ?.let {
                person.names =
                    normalizeName(it)
            }

        request.paternalSurname
            ?.let {
                person.paternalSurname =
                    normalizeName(it)
            }

        request.maternalSurname
            ?.let {
                person.maternalSurname =
                    normalizeOptionalName(it)
            }

        request.isActive
            ?.let {
                person.isActive =
                    it
            }

        person.updatedByUserId =
            getCurrentInternalUserId(
                authentication
            )

        return toResponse(
            personRepository.save(
                person
            )
        )
    }

    /*
     * Estos métodos también nos servirán desde ParticipantService.
     */

    @Transactional(readOnly = true)
    fun findEntityByCode(
        code: UUID
    ): PersonJpaEntity {

        return personRepository
            .findByCode(code)
            ?: throw ResourceNotFoundException(
                errorCode =
                    "PERSON_NOT_FOUND",

                message =
                    "Persona no encontrada"
            )
    }

    @Transactional(readOnly = true)
    fun findEntityByDocumentNumberOrNull(
        documentNumber: String
    ): PersonJpaEntity? {

        return personRepository
            .findByDocumentNumber(
                normalizeDocumentNumber(
                    documentNumber
                )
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

    private fun normalizeDocumentNumber(
        value: String
    ): String {

        return value
            .trim()
            .uppercase(Locale.ROOT)
    }

    private fun normalizeEmail(
        value: String?
    ): String? {

        return value
            ?.trim()
            ?.takeIf {
                it.isNotBlank()
            }
            ?.lowercase(Locale.ROOT)
    }

    private fun normalizeName(
        value: String
    ): String {

        return value
            .trim()
            .replace(
                Regex("\\s+"),
                " "
            )
    }

    private fun normalizeOptionalName(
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

    private fun toResponse(
        person: PersonJpaEntity
    ): PersonResponse {

        val fullName =
            listOfNotNull(
                person.names,
                person.paternalSurname,
                person.maternalSurname
            )
                .joinToString(" ")

        return PersonResponse(
            code =
                person.code,

            names =
                person.names,

            paternalSurname =
                person.paternalSurname,

            maternalSurname =
                person.maternalSurname,

            fullName =
                fullName,

            documentNumber =
                person.documentNumber,

            email =
                person.email,

            isActive =
                person.isActive,

            createdAt =
                person.createdAt,

            updatedAt =
                person.updatedAt
        )
    }
}