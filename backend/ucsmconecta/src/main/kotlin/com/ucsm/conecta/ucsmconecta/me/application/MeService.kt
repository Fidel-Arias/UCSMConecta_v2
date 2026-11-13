package com.ucsm.conecta.ucsmconecta.me.application

import com.ucsm.conecta.ucsmconecta.conferenceday.infraestructure.persistence.ConferenceDayJpaRepository
import com.ucsm.conecta.ucsmconecta.me.api.dto.MeCongressResponse
import com.ucsm.conecta.ucsmconecta.me.api.dto.MeProfileResponse
import com.ucsm.conecta.ucsmconecta.me.api.dto.MeScheduleResponse
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationregistration.domain.PresentationRegistrationStatus
import com.ucsm.conecta.ucsmconecta.presentationregistration.infraestructure.persistence.PresentationRegistrationJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationsession.infraestructure.persistence.PresentationSessionJpaRepository
import com.ucsm.conecta.ucsmconecta.presentationspeaker.infraestructure.persistence.PresentationSpeakerJpaRepository
import com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence.CongressJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.timeblock.infraestructure.persistence.TimeBlockJpaRepository
import org.springframework.security.core.Authentication
import com.ucsm.conecta.ucsmconecta.shared.util.TtlCache
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.util.UUID

@Service
class MeService(

    private val currentParticipantResolver:
    CurrentParticipantResolver,

    private val participantCongressRepository:
    ParticipantCongressJpaRepository,

    private val congressRepository:
    CongressJpaRepository,

    private val conferenceDayRepository:
    ConferenceDayJpaRepository,

    private val timeBlockRepository:
    TimeBlockJpaRepository,

    private val presentationSessionRepository:
    PresentationSessionJpaRepository,

    private val presentationSpeakerRepository:
    PresentationSpeakerJpaRepository,

    private val registrationRepository:
    PresentationRegistrationJpaRepository,

    private val qrGeneratorService:
    com.ucsm.conecta.ucsmconecta.participantcongress.application.QrGeneratorService
) {

    /** 15 s: los cambios del cronograma y los cupos se ven con ese retraso máximo. */
    private val scheduleCache = TtlCache<UUID, List<MeScheduleResponse.DaySummary>>(Duration.ofSeconds(15))

    @Transactional(readOnly = true)
    fun getQrImageBytes(
        congressCode: UUID,
        authentication: Authentication
    ): ByteArray {
        val participant = currentParticipantResolver.resolve(authentication)
        val participantId = requireNotNull(participant.id)

        val participantCongress = participantCongressRepository
            .findByParticipantIdAndCongressCodeWithDetails(
                participantId = participantId,
                congressCode = congressCode
            )
            ?: throw ResourceNotFoundException(
                errorCode = "MY_CONGRESS_NOT_FOUND",
                message = "El participante no se encuentra inscrito en este congreso"
            )

        return qrGeneratorService.getQrImageBytes(participantCongress.code)
    }

    @Transactional(readOnly = true)
    fun getQrImageResource(
        congressCode: UUID,
        authentication: Authentication
    ): org.springframework.core.io.Resource {
        val bytes = getQrImageBytes(congressCode, authentication)
        return org.springframework.core.io.ByteArrayResource(bytes)
    }

    @Transactional(readOnly = true)
    fun getProfile(
        authentication: Authentication
    ): MeProfileResponse {

        val participant =
            currentParticipantResolver
                .resolve(authentication)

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
            )
                .joinToString(" ")

        return MeProfileResponse(
            participantCode =
                participant.code,

            person =
                MeProfileResponse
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
                            person.email
                    ),

            participantType =
                MeProfileResponse
                    .ParticipantTypeSummary(
                        code =
                            participantType.code,

                        name =
                            participantType.description
                    ),

            professionalSchool =
                MeProfileResponse
                    .ProfessionalSchoolSummary(
                        code =
                            school.code,

                        name =
                            school.name,

                        acronym =
                            school.schoolKey
                    )
        )
    }

    @Transactional(readOnly = true)
    fun getCongresses(
        authentication: Authentication
    ): List<MeCongressResponse> {

        val participant =
            currentParticipantResolver
                .resolve(authentication)

        val participantId =
            requireNotNull(
                participant.id
            )

        return participantCongressRepository
            .findAllByParticipantIdWithDetails(
                participantId
            )
            .map {
                toCongressResponse(it)
            }
    }

    @Transactional(readOnly = true)
    fun getCongress(
        congressCode: UUID,
        authentication: Authentication
    ): MeCongressResponse {

        val participant =
            currentParticipantResolver
                .resolve(authentication)

        val participantId =
            requireNotNull(
                participant.id
            )

        val participantCongress =
            participantCongressRepository
                .findByParticipantIdAndCongressCodeWithDetails(
                    participantId =
                        participantId,

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "MY_CONGRESS_NOT_FOUND",

                    message =
                        "El participante no se encuentra inscrito en este congreso"
                )

        return toCongressResponse(
            participantCongress
        )
    }

    private fun toCongressResponse(
        pc:
        com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaEntity
    ): MeCongressResponse {

        val congress =
            pc.congress

        return MeCongressResponse(
            participantCongressCode =
                pc.code,

            status =
                pc.status,

            registeredAt =
                pc.registeredAt,

            congress =
                MeCongressResponse
                    .CongressSummary(
                        code =
                            congress.code,

                        acronym =
                            congress.acronym,

                        name =
                            congress.name,

                        startDate =
                            congress.startDate,

                        endDate =
                            congress.endDate,

                        isActive =
                            congress.isActive
                    )
        )
    }

    @Transactional(readOnly = true)
    fun getSchedule(
        congressCode: UUID,
        authentication: Authentication
    ): MeScheduleResponse {

        var participantCongressId: Long? = null
        val congress = try {
            val participant = currentParticipantResolver.resolve(authentication)
            val pId = requireNotNull(participant.id)
            val pc = participantCongressRepository.findByParticipantIdAndCongressCodeWithDetails(
                participantId = pId,
                congressCode = congressCode
            )
            if (pc != null) {
                participantCongressId = pc.id
                pc.congress
            } else {
                congressRepository.findByCode(congressCode)
                    ?: throw ResourceNotFoundException("CONGRESS_NOT_FOUND", "Congreso no encontrado")
            }
        } catch (_: Exception) {
            congressRepository.findByCode(congressCode)
                ?: throw ResourceNotFoundException("CONGRESS_NOT_FOUND", "Congreso no encontrado")
        }

        val shared = scheduleCache.get(congressCode) { buildSharedDays(congressCode) }

        // Solo lo propio de cada usuario: una consulta con sus inscripciones activas
        val mine: Map<UUID, MeScheduleResponse.MyRegistrationSummary> = participantCongressId
            ?.let { registrationRepository.findAllByParticipantCongressIdWithDetails(it) }
            ?.filter { it.status == PresentationRegistrationStatus.ACTIVE }
            ?.associate {
                it.presentationSession.code to MeScheduleResponse.MyRegistrationSummary(code = it.code, status = it.status)
            }
            .orEmpty()

        val days = if (mine.isEmpty()) shared else shared.map { day ->
            day.copy(blocks = day.blocks.map { block ->
                block.copy(sessions = block.sessions.map { session -> session.copy(myRegistration = mine[session.code]) })
            })
        }

        return MeScheduleResponse(
            congress =
                MeScheduleResponse
                    .CongressSummary(
                        code =
                            congress.code,

                        acronym =
                            congress.acronym,

                        name =
                            congress.name
                    ),

            days =
                days
        )
    }

    /**
     * Cronograma común a todos los usuarios (sin `myRegistration`). Es lo que más consultas cuesta
     * (días, bloques, sesiones, ponentes y conteos), así que se guarda unos segundos en memoria.
     */
    private fun buildSharedDays(congressCode: UUID): List<MeScheduleResponse.DaySummary> {
        return conferenceDayRepository
                .findActiveByCongressCode(
                    congressCode
                )
                .map { day ->

                    val dayId =
                        requireNotNull(
                            day.id
                        )

                    val blocks =
                        timeBlockRepository
                            .findActiveByConferenceDayId(
                                dayId
                            )
                            .map { block ->

                                val blockId =
                                    requireNotNull(
                                        block.id
                                    )

                                val sessions =
                                    presentationSessionRepository
                                        .findActiveByTimeBlockIdWithDetails(
                                            blockId
                                        )
                                        .map { session ->

                                            val presentation =
                                                session.presentation

                                            val location =
                                                session.location

                                            val presentationId =
                                                requireNotNull(
                                                    presentation.id
                                                )

                                            val speakers =
                                                presentationSpeakerRepository
                                                    .findActiveByPresentationId(
                                                        presentationId
                                                    )
                                                    .map { relation ->

                                                        val speaker =
                                                            relation.speaker

                                                        val fullName =
                                                            listOfNotNull(
                                                                speaker.names,
                                                                speaker.paternalSurname,
                                                                speaker.maternalSurname
                                                            )
                                                                .joinToString(" ")

                                                        MeScheduleResponse
                                                            .SpeakerSummary(
                                                                code =
                                                                    speaker.code,

                                                                fullName =
                                                                    fullName,

                                                                academicDegree =
                                                                    speaker
                                                                        .academicDegree
                                                                        ?.description
                                                            )
                                                    }

                                            MeScheduleResponse
                                                .SessionSummary(
                                                    code =
                                                        session.code,

                                                    presentation =
                                                        MeScheduleResponse
                                                            .PresentationSummary(
                                                                code =
                                                                    presentation.code,

                                                                title =
                                                                    presentation.title,

                                                                description =
                                                                    presentation.description
                                                            ),

                                                    location =
                                                        MeScheduleResponse
                                                            .LocationSummary(
                                                                code =
                                                                    location.code,

                                                                name =
                                                                    location.name,

                                                                description =
                                                                    location.description,

                                                                capacity =
                                                                    location.capacity
                                                            ),

                                                    speakers =
                                                        speakers,

                                                    myRegistration =
                                                        null,

                                                    registeredCount =
                                                        registrationRepository
                                                            .countActiveByPresentationSessionId(
                                                                requireNotNull(session.id)
                                                            )
                                                            .toInt()
                                                )
                                        }

                                MeScheduleResponse
                                    .TimeBlockSummary(
                                        id =
                                            block.id,

                                        code =
                                            block.code,

                                        startTime =
                                            block.startTime,

                                        endTime =
                                            block.endTime,

                                        sessions =
                                            sessions
                                    )
                            }

                    MeScheduleResponse
                        .DaySummary(
                            code =
                                day.code,

                            date =
                                day.date,

                            blocks =
                                blocks
                        )
                }
    }
}
