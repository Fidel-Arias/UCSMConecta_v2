package com.ucsm.conecta.ucsmconecta.participantcongress.application

import com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence.CongressJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import com.ucsm.conecta.ucsmconecta.participant.infraestructure.persistence.ParticipantJpaRepository
import com.ucsm.conecta.ucsmconecta.participantcongress.api.dto.ParticipantCongressResponse
import com.ucsm.conecta.ucsmconecta.participantcongress.api.dto.RegisterParticipantRequest
import com.ucsm.conecta.ucsmconecta.participantcongress.api.dto.UpdateParticipantCongressStatusRequest
import com.ucsm.conecta.ucsmconecta.participantcongress.domain.ParticipantCongressStatus
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaEntity
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import com.ucsm.conecta.ucsmconecta.shared.exception.BusinessRuleException
import com.ucsm.conecta.ucsmconecta.shared.exception.ConflictException
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.shared.security.authorization.AuthenticatedUserResolver
import com.ucsm.conecta.ucsmconecta.shared.util.UuidV7Generator
import org.springframework.data.domain.PageRequest
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class ParticipantCongressService(

    private val participantCongressRepository:
    ParticipantCongressJpaRepository,

    private val participantRepository:
    ParticipantJpaRepository,

    private val congressRepository:
    CongressJpaRepository,

    private val userAccountRepository:
    UserAccountJpaRepository,

    private val authenticatedUserResolver:
    AuthenticatedUserResolver,

    private val uuidV7Generator:
    UuidV7Generator,

    private val qrGeneratorService:
    QrGeneratorService
) {

    @Transactional
    fun register(
        congressCode: UUID,
        request: RegisterParticipantRequest,
        authentication: Authentication
    ): ParticipantCongressResponse {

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
                    "No se puede registrar participantes en un congreso inactivo"
            )
        }

        val participant =
            participantRepository
                .findByCodeWithDetails(
                    request.participantCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PARTICIPANT_NOT_FOUND",

                    message =
                        "Participante no encontrado"
                )

        if (!participant.isActive) {

            throw BusinessRuleException(
                errorCode =
                    "PARTICIPANT_INACTIVE",

                message =
                    "No se puede inscribir un participante inactivo"
            )
        }

        if (!participant.person.isActive) {

            throw BusinessRuleException(
                errorCode =
                    "PERSON_INACTIVE",

                message =
                    "La persona asociada al participante se encuentra inactiva"
            )
        }

        /*
         * Regla crítica.
         *
         * La misma regla también está protegida por:
         * trg_validate_participant_congress_school
         */
        if (
            participant.professionalSchool.id !=
            congress.professionalSchool.id
        ) {

            throw BusinessRuleException(
                errorCode =
                    "PARTICIPANT_SCHOOL_MISMATCH",

                message =
                    "El participante pertenece a una escuela profesional diferente a la del congreso"
            )
        }

        val participantId =
            requireNotNull(
                participant.id
            )

        val congressId =
            requireNotNull(
                congress.id
            )

        if (
            participantCongressRepository
                .existsByParticipantIdAndCongressId(
                    participantId,
                    congressId
                )
        ) {

            throw ConflictException(
                errorCode =
                    "PARTICIPANT_ALREADY_REGISTERED_IN_CONGRESS",

                message =
                    "El participante ya se encuentra registrado en este congreso"
            )
        }

        val currentUserId =
            getCurrentInternalUserId(
                authentication
            )

        val registration =
            ParticipantCongressJpaEntity(
                code =
                    uuidV7Generator.generate(),

                participant =
                    participant,

                congress =
                    congress,

                status =
                    ParticipantCongressStatus.REGISTERED,

                qrTokenHash =
                    null
            )

        registration.createdByUserId =
            currentUserId

        registration.updatedByUserId =
            currentUserId

        val saved = participantCongressRepository.save(registration)
        val qrResult = qrGeneratorService.generateAndSaveQrCode(saved.code)
        saved.qrTokenHash = qrResult.tokenHash
        val finalSaved = participantCongressRepository.save(saved)

        return toResponse(finalSaved)
    }

    @Transactional(readOnly = true)
    fun findByCode(
        congressCode: UUID,
        registrationCode: UUID
    ): ParticipantCongressResponse {

        val registration =
            participantCongressRepository
                .findByCodeAndCongressCodeWithDetails(
                    registrationCode =
                        registrationCode,

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PARTICIPANT_CONGRESS_NOT_FOUND",

                    message =
                        "Inscripción no encontrada"
                )

        return toResponse(
            registration
        )
    }

    @Transactional(readOnly = true)
    fun search(
        congressCode: UUID,
        search: String?,
        status: ParticipantCongressStatus?,
        page: Int,
        size: Int
    ): PageResponse<ParticipantCongressResponse> {

        /*
         * Primero comprobamos que el congreso realmente exista.
         */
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

        val pageable =
            PageRequest.of(
                page,
                size
            )

        val statusValue =
            status?.name

        val result =
            if (normalizedSearch == null) {

                participantCongressRepository
                    .findAllByCongressCode(
                        congressCode =
                            congressCode,

                        status =
                            statusValue,

                        pageable =
                            pageable
                    )

            } else {

                participantCongressRepository
                    .searchByCongressCode(
                        congressCode =
                            congressCode,

                        search =
                            normalizedSearch,

                        status =
                            statusValue,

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
    fun updateStatus(
        congressCode: UUID,
        registrationCode: UUID,
        request:
        UpdateParticipantCongressStatusRequest,
        authentication: Authentication
    ): ParticipantCongressResponse {

        val registration =
            participantCongressRepository
                .findByCodeAndCongressCodeWithDetails(
                    registrationCode =
                        registrationCode,

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PARTICIPANT_CONGRESS_NOT_FOUND",

                    message =
                        "Inscripción no encontrada"
                )

        validateStatusTransition(
            current =
                registration.status,

            target =
                request.status
        )

        registration.status =
            request.status

        registration.updatedByUserId =
            getCurrentInternalUserId(
                authentication
            )

        return toResponse(
            participantCongressRepository
                .save(registration)
        )
    }

    private fun validateStatusTransition(
        current: ParticipantCongressStatus,
        target: ParticipantCongressStatus
    ) {

        if (current == target) {
            return
        }

        /*
         * COMPLETED es un estado terminal.
         */
        if (
            current ==
            ParticipantCongressStatus.COMPLETED
        ) {

            throw BusinessRuleException(
                errorCode =
                    "PARTICIPANT_CONGRESS_STATUS_FINAL",

                message =
                    "Una inscripción completada no puede cambiar de estado"
            )
        }

        /*
         * Primera versión de nuestra máquina de estados.
         */
        val allowed =
            when (current) {

                ParticipantCongressStatus.REGISTERED ->
                    setOf(
                        ParticipantCongressStatus.OBSERVED,
                        ParticipantCongressStatus.SUSPENDED,
                        ParticipantCongressStatus.CANCELLED,
                        ParticipantCongressStatus.COMPLETED
                    )

                ParticipantCongressStatus.OBSERVED ->
                    setOf(
                        ParticipantCongressStatus.REGISTERED,
                        ParticipantCongressStatus.SUSPENDED,
                        ParticipantCongressStatus.CANCELLED,
                        ParticipantCongressStatus.COMPLETED
                    )

                ParticipantCongressStatus.SUSPENDED ->
                    setOf(
                        ParticipantCongressStatus.REGISTERED,
                        ParticipantCongressStatus.CANCELLED
                    )

                ParticipantCongressStatus.CANCELLED ->
                    setOf(
                        ParticipantCongressStatus.REGISTERED
                    )

                ParticipantCongressStatus.COMPLETED ->
                    emptySet()
            }

        if (target !in allowed) {

            throw BusinessRuleException(
                errorCode =
                    "INVALID_PARTICIPANT_CONGRESS_STATUS_TRANSITION",

                message =
                    "No se puede cambiar el estado de $current a $target"
            )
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
        registration:
        ParticipantCongressJpaEntity
    ): ParticipantCongressResponse {

        val participant =
            registration.participant

        val person =
            participant.person

        val school =
            participant.professionalSchool

        val congress =
            registration.congress

        val congressSchool =
            congress.professionalSchool

        val fullName =
            listOfNotNull(
                person.names,
                person.paternalSurname,
                person.maternalSurname
            ).joinToString(" ")

        return ParticipantCongressResponse(
            code =
                registration.code,

            status =
                registration.status,

            registeredAt =
                registration.registeredAt,

            updatedAt =
                registration.updatedAt,

            qrConfigured =
                registration.qrTokenHash != null,

            participant =
                ParticipantCongressResponse
                    .ParticipantSummary(
                        code =
                            participant.code,

                        personCode =
                            person.code,

                        fullName =
                            fullName,

                        documentNumber =
                            person.documentNumber,

                        email =
                            person.email,

                        participantType =
                            participant
                                .participantType
                                .typeKey,

                        professionalSchoolCode =
                            school.code,

                        professionalSchoolKey =
                            school.schoolKey
                    ),

            congress =
                ParticipantCongressResponse
                    .CongressSummary(
                        code =
                            congress.code,

                        acronym =
                            congress.acronym,

                        name =
                            congress.name,

                        professionalSchoolCode =
                            congressSchool.code,

                        professionalSchoolKey =
                            congressSchool.schoolKey
                    )
        )
    }

    @Transactional(readOnly = true)
    fun getQrImageBytes(
        congressCode: UUID,
        registrationCode: UUID
    ): ByteArray {
        val pc = participantCongressRepository
            .findByCodeAndCongressCodeWithDetails(
                registrationCode = registrationCode,
                congressCode = congressCode
            )
            ?: throw ResourceNotFoundException(
                errorCode = "REGISTRATION_NOT_FOUND",
                message = "Inscripción al congreso no encontrada"
            )

        return qrGeneratorService.getQrImageBytes(pc.code)
    }

    @Transactional(readOnly = true)
    fun getQrImageResource(
        congressCode: UUID,
        registrationCode: UUID
    ): org.springframework.core.io.Resource {
        val bytes = getQrImageBytes(congressCode, registrationCode)
        return org.springframework.core.io.ByteArrayResource(bytes)
    }

    /**
     * ZIP con el QR de cada participante del congreso, nombrado con su nombre. Con [status] solo incluye
     * a los participantes en ese estado. Quienes no tienen QR configurado se omiten y se listan en LEEME.txt.
     */
    @Transactional(readOnly = true)
    fun exportQrZip(
        congressCode: UUID,
        status: ParticipantCongressStatus?
    ): ByteArray {
        congressRepository.findByCodeWithProfessionalSchool(congressCode)
            ?: throw ResourceNotFoundException(
                errorCode = "CONGRESS_NOT_FOUND",
                message = "Congreso no encontrado"
            )

        val registrations = participantCongressRepository
            .findAllByCongressCodeWithPerson(congressCode)
            .filter { status == null || it.status == status }

        fun fullName(pc: ParticipantCongressJpaEntity): String {
            val person = pc.participant.person
            return listOfNotNull(person.names, person.paternalSurname, person.maternalSurname).joinToString(" ")
        }

        val (withQr, withoutQr) = registrations.partition { it.qrTokenHash != null }

        return QrZipExporter.zip(
            entries = withQr.map {
                QrZipEntry(
                    fullName = fullName(it),
                    documentNumber = it.participant.person.documentNumber,
                    png = qrGeneratorService.getQrImageBytes(it.code)
                )
            },
            skipped = withoutQr.map { fullName(it) }
        )
    }
}
