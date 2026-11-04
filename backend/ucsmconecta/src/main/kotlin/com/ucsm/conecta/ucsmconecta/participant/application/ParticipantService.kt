package com.ucsm.conecta.ucsmconecta.participant.application

import com.ucsm.conecta.ucsmconecta.academic.participanttype.infraestructure.persistence.ParticipantTypeJpaRepository
import com.ucsm.conecta.ucsmconecta.academic.professionalschool.infraestructure.persistence.ProfessionalSchoolJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.person.infraestructure.persistence.PersonJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence.RoleJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence.UserRoleJpaEntity
import com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence.UserRoleJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaEntity
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import com.ucsm.conecta.ucsmconecta.participant.api.dto.CreateParticipantRequest
import com.ucsm.conecta.ucsmconecta.participant.api.dto.ParticipantResponse
import com.ucsm.conecta.ucsmconecta.participant.api.dto.UpdateParticipantRequest
import com.ucsm.conecta.ucsmconecta.participant.infraestructure.persistence.ParticipantJpaEntity
import com.ucsm.conecta.ucsmconecta.participant.infraestructure.persistence.ParticipantJpaRepository
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import com.ucsm.conecta.ucsmconecta.shared.exception.BusinessRuleException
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
class ParticipantService(

    private val participantRepository:
    ParticipantJpaRepository,

    private val personRepository:
    PersonJpaRepository,

    private val participantTypeRepository:
    ParticipantTypeJpaRepository,

    private val professionalSchoolRepository:
    ProfessionalSchoolJpaRepository,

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
    UuidV7Generator,

    private val participantCongressRepository:
    ParticipantCongressJpaRepository,
) {

    @Transactional
    fun create(
        request: CreateParticipantRequest,
        authentication: Authentication
    ): ParticipantResponse {

        val person =
            personRepository
                .findByCode(
                    request.personCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PERSON_NOT_FOUND",

                    message =
                        "Persona no encontrada"
                )

        val personId =
            requireNotNull(
                person.id
            )

        if (
            participantRepository
                .existsByPersonId(
                    personId
                )
        ) {
            throw ConflictException(
                errorCode =
                    "PARTICIPANT_ALREADY_EXISTS_FOR_PERSON",

                message =
                    "La persona ya se encuentra registrada como participante"
            )
        }

        if (!person.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "PERSON_INACTIVE",

                message =
                    "No se puede registrar como participante una persona inactiva"
            )
        }

        val participantType =
            participantTypeRepository
                .findByCode(
                    request.participantTypeCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PARTICIPANT_TYPE_NOT_FOUND",

                    message =
                        "Tipo de participante no encontrado"
                )

        if (!participantType.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "PARTICIPANT_TYPE_INACTIVE",

                message =
                    "El tipo de participante no está activo"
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

        // Verificar y asegurar cuenta de usuario para la app móvil
        if (userAccountRepository.findByIdentifier(person.documentNumber) == null) {
            val userAccount = UserAccountJpaEntity(
                code = uuidV7Generator.generate(),
                person = person,
                passwordHash = passwordEncoder.encode(person.documentNumber)!!,
                isActive = true
            )
            userAccount.createdByUserId = currentUserId
            userAccount.updatedByUserId = currentUserId
            val savedUserAccount = userAccountRepository.save(userAccount)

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
        }

        val participant =
            ParticipantJpaEntity(
                code =
                    uuidV7Generator.generate(),

                person =
                    person,

                participantType =
                    participantType,

                professionalSchool =
                    professionalSchool,

                isActive =
                    true
            )

        participant.createdByUserId =
            currentUserId

        participant.updatedByUserId =
            currentUserId

        return toResponse(
            participantRepository
                .save(participant)
        )
    }

    @Transactional(readOnly = true)
    fun findByCode(
        code: UUID
    ): ParticipantResponse {

        val participant =
            participantRepository
                .findByCodeWithDetails(
                    code
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PARTICIPANT_NOT_FOUND",

                    message =
                        "Participante no encontrado"
                )

        return toResponse(
            participant
        )
    }

    @Transactional(readOnly = true)
    fun findByDocumentNumber(
        documentNumber: String
    ): ParticipantResponse {

        val normalized =
            documentNumber
                .trim()
                .uppercase(
                    Locale.ROOT
                )

        val participant =
            participantRepository
                .findByDocumentNumberWithDetails(
                    normalized
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PARTICIPANT_NOT_FOUND",

                    message =
                        "Participante no encontrado"
                )

        return toResponse(
            participant
        )
    }

    @Transactional(readOnly = true)
    fun search(
        search: String?,
        active: Boolean?,
        page: Int,
        size: Int
    ): PageResponse<ParticipantResponse> {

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
            if (
                normalizedSearch == null
            ) {

                participantRepository
                    .searchWithoutText(
                        active =
                            active,

                        pageable =
                            pageable
                    )

            } else {

                participantRepository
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
        request: UpdateParticipantRequest,
        authentication: Authentication
    ): ParticipantResponse {

        val participant =
            participantRepository
                .findByCodeWithDetails(
                    code
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PARTICIPANT_NOT_FOUND",
                    message =
                        "Participante no encontrado"
                )

        val currentUserId =
            getCurrentInternalUserId(
                authentication
            )

        val person = participant.person
        val personId = requireNotNull(person.id)

        request.names?.let {
            if (it.isNotBlank()) person.names = it.trim()
        }
        request.paternalSurname?.let {
            if (it.isNotBlank()) person.paternalSurname = it.trim()
        }
        request.maternalSurname?.let {
            person.maternalSurname = it.trim().ifBlank { null }
        }

        request.documentNumber?.let { docNumber ->
            val trimmedDoc = docNumber.trim()
            if (trimmedDoc.isNotBlank() && trimmedDoc != person.documentNumber) {
                if (personRepository.existsByDocumentNumberAndIdNot(trimmedDoc, personId)) {
                    throw ConflictException(
                        errorCode = "DOCUMENT_NUMBER_ALREADY_EXISTS",
                        message = "El número de documento ya está registrado"
                    )
                }
                person.documentNumber = trimmedDoc
            }
        }

        request.email?.let { email ->
            val trimmedEmail = email.trim()
            if (trimmedEmail.isNotBlank() && !trimmedEmail.equals(person.email, ignoreCase = true)) {
                if (personRepository.existsByEmailIgnoreCaseAndIdNot(trimmedEmail, personId)) {
                    throw ConflictException(
                        errorCode = "EMAIL_ALREADY_EXISTS",
                        message = "El correo electrónico ya está registrado"
                    )
                }
                person.email = trimmedEmail
            }
        }

        request.isActive?.let {
            person.isActive = it
        }

        person.updatedByUserId = currentUserId
        personRepository.save(person)

        val existingAccount = userAccountRepository.findByPersonId(personId)
        if (!request.password.isNullOrBlank()) {
            val encodedPassword = passwordEncoder.encode(request.password)!!
            if (existingAccount != null) {
                existingAccount.passwordHash = encodedPassword
                existingAccount.updatedByUserId = currentUserId
                userAccountRepository.save(existingAccount)
            } else {
                val newAccount = UserAccountJpaEntity(
                    code = uuidV7Generator.generate(),
                    person = person,
                    passwordHash = encodedPassword,
                    isActive = request.isActive ?: true
                ).apply {
                    createdByUserId = currentUserId
                }
                val savedAccount = userAccountRepository.save(newAccount)
                val participantRole = roleRepository.findByRoleKey("ROLE_PARTICIPANT")
                    ?: roleRepository.findByRoleKey("PARTICIPANT")
                if (participantRole != null) {
                    userRoleRepository.save(
                        UserRoleJpaEntity(
                            user = savedAccount,
                            role = participantRole
                        )
                    )
                }
            }
        } else if (request.isActive != null && existingAccount != null) {
            existingAccount.isActive = request.isActive
            existingAccount.updatedByUserId = currentUserId
            userAccountRepository.save(existingAccount)
        }

        request.participantTypeCode
            ?.let { participantTypeCode ->
                if (participantTypeCode != participant.participantType.code) {
                    val participantType =
                        participantTypeRepository
                            .findByCode(
                                participantTypeCode
                            )
                            ?: throw ResourceNotFoundException(
                                errorCode =
                                    "PARTICIPANT_TYPE_NOT_FOUND",
                                message =
                                    "Tipo de participante no encontrado"
                            )

                    if (!participantType.isActive) {
                        throw BusinessRuleException(
                            errorCode =
                                "PARTICIPANT_TYPE_INACTIVE",
                            message =
                                "El tipo de participante no está activo"
                        )
                    }

                    participant.participantType =
                        participantType
                }
            }

        request.professionalSchoolCode
            ?.let { schoolCode ->
                if (schoolCode != participant.professionalSchool.code) {
                    val participantId =
                        requireNotNull(
                            participant.id
                        )

                    if (
                        participantCongressRepository
                            .existsByParticipantId(
                                participantId
                            )
                    ) {
                        throw BusinessRuleException(
                            errorCode =
                                "PARTICIPANT_SCHOOL_CHANGE_NOT_ALLOWED",
                            message =
                                "No se puede cambiar la escuela profesional de un participante que ya tiene inscripciones en congresos"
                        )
                    }

                    val professionalSchool =
                        professionalSchoolRepository
                            .findByCode(
                                schoolCode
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

                    participant.professionalSchool =
                        professionalSchool
                }
            }

        request.isActive
            ?.let {
                participant.isActive = it
            }

        participant.updatedByUserId = currentUserId

        return toResponse(
            participantRepository
                .save(participant)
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
        participant:
        ParticipantJpaEntity
    ): ParticipantResponse {

        val person =
            participant.person

        val participantType =
            participant.participantType

        val school =
            participant.professionalSchool

        val fullName =
            listOfNotNull(
                person.names,
                person.paternalSurname,
                person.maternalSurname
            ).joinToString(" ")

        return ParticipantResponse(
            code =
                participant.code,

            person =
                ParticipantResponse
                    .PersonSummary(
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
                            person.isActive
                    ),

            participantType =
                ParticipantResponse
                    .ParticipantTypeSummary(
                        code =
                            participantType.code,

                        typeKey =
                            participantType.typeKey,

                        description =
                            participantType.description
                    ),

            professionalSchool =
                ParticipantResponse
                    .ProfessionalSchoolSummary(
                        code =
                            school.code,

                        schoolKey =
                            school.schoolKey,

                        name =
                            school.name
                    ),

            isActive =
                participant.isActive,

            createdAt =
                participant.createdAt,

            updatedAt =
                participant.updatedAt
        )
    }
}