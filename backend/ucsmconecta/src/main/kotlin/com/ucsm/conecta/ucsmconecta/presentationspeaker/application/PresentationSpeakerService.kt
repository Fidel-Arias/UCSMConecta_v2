package com.ucsm.conecta.ucsmconecta.presentationspeaker.application

import com.ucsm.conecta.ucsmconecta.presentation.infraestructure.persistence.PresentationJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationspeaker.api.dto.AssignSpeakerRequest
import com.ucsm.conecta.ucsmconecta.presentationspeaker.api.dto.PresentationSpeakerResponse
import com.ucsm.conecta.ucsmconecta.presentationspeaker.infraestructure.persistence.PresentationSpeakerJpaEntity
import com.ucsm.conecta.ucsmconecta.presentationspeaker.infraestructure.persistence.PresentationSpeakerJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.exception.BusinessRuleException
import com.ucsm.conecta.ucsmconecta.shared.exception.ConflictException
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.speaker.infraestructure.persistence.SpeakerJpaRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class PresentationSpeakerService(

    private val presentationSpeakerRepository:
    PresentationSpeakerJpaRepository,

    private val presentationRepository:
    PresentationJpaRepository,

    private val speakerRepository:
    SpeakerJpaRepository
) {

    @Transactional
    fun assign(
        congressCode: UUID,
        presentationCode: UUID,
        request: AssignSpeakerRequest
    ): PresentationSpeakerResponse {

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

        if (!presentation.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "PRESENTATION_INACTIVE",

                message =
                    "No se pueden asignar ponentes a una presentación inactiva"
            )
        }

        val speaker =
            speakerRepository
                .findByCodeWithAcademicDegree(
                    request.speakerCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "SPEAKER_NOT_FOUND",

                    message =
                        "Ponente no encontrado"
                )

        if (!speaker.isActive) {
            throw BusinessRuleException(
                errorCode =
                    "SPEAKER_INACTIVE",

                message =
                    "No se puede asignar un ponente inactivo"
            )
        }

        val presentationId =
            requireNotNull(
                presentation.id
            )

        val speakerId =
            requireNotNull(
                speaker.id
            )

        if (
            presentationSpeakerRepository
                .existsByPresentationIdAndSpeakerId(
                    presentationId,
                    speakerId
                )
        ) {
            throw ConflictException(
                errorCode =
                    "SPEAKER_ALREADY_ASSIGNED",

                message =
                    "El ponente ya está asignado a esta presentación"
            )
        }

        val association =
            PresentationSpeakerJpaEntity(
                presentation =
                    presentation,

                speaker =
                    speaker
            )

        return toResponse(
            presentationSpeakerRepository
                .save(association)
        )
    }

    @Transactional(readOnly = true)
    fun findAll(
        congressCode: UUID,
        presentationCode: UUID
    ): List<PresentationSpeakerResponse> {

        /*
         * Primero comprobamos que la presentación realmente
         * pertenece al congreso, incluso si todavía no tiene
         * speakers asociados.
         */
        presentationRepository
            .findByCodeAndCongressCode(
                presentationCode,
                congressCode
            )
            ?: throw ResourceNotFoundException(
                errorCode =
                    "PRESENTATION_NOT_FOUND",

                message =
                    "Presentación no encontrada"
            )

        return presentationSpeakerRepository
            .findAllByPresentation(
                presentationCode =
                    presentationCode,

                congressCode =
                    congressCode
            )
            .map {
                toResponse(it)
            }
    }

    @Transactional
    fun remove(
        congressCode: UUID,
        presentationCode: UUID,
        speakerCode: UUID
    ) {

        val association =
            presentationSpeakerRepository
                .findAssociation(
                    presentationCode =
                        presentationCode,

                    speakerCode =
                        speakerCode,

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "PRESENTATION_SPEAKER_NOT_FOUND",

                    message =
                        "El ponente no está asignado a esta presentación"
                )

        presentationSpeakerRepository
            .delete(association)
    }

    private fun toResponse(
        association:
        PresentationSpeakerJpaEntity
    ): PresentationSpeakerResponse {

        val speaker =
            association.speaker

        val fullName =
            listOfNotNull(
                speaker.names,
                speaker.paternalSurname,
                speaker.maternalSurname
            )
                .joinToString(" ")

        return PresentationSpeakerResponse(
            speakerCode =
                speaker.code,

            fullName =
                fullName,

            academicDegree =
                speaker.academicDegree
                    ?.let {
                        PresentationSpeakerResponse
                            .AcademicDegreeSummary(
                                code =
                                    it.code,

                                degreeKey =
                                    it.degreeKey,

                                description =
                                    it.description
                            )
                    },

            createdAt =
                association.createdAt
        )
    }
}