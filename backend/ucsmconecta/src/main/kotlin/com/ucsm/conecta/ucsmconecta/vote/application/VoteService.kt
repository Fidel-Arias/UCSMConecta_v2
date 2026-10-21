package com.ucsm.conecta.ucsmconecta.vote.application

import com.ucsm.conecta.ucsmconecta.attendance.domain.AttendanceStatus
import com.ucsm.conecta.ucsmconecta.attendance.infraestructure.persistence.AttendanceJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import com.ucsm.conecta.ucsmconecta.shared.exception.BusinessRuleException
import com.ucsm.conecta.ucsmconecta.shared.exception.ConflictException
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.shared.util.UuidV7Generator
import com.ucsm.conecta.ucsmconecta.vote.api.dto.CreateVoteRequest
import com.ucsm.conecta.ucsmconecta.vote.api.dto.UpdateVoteRequest
import com.ucsm.conecta.ucsmconecta.vote.api.dto.VoteResponse
import com.ucsm.conecta.ucsmconecta.vote.infraestructure.persistence.VoteJpaEntity
import com.ucsm.conecta.ucsmconecta.vote.infraestructure.persistence.VoteJpaRepository
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class VoteService(

    private val voteRepository:
    VoteJpaRepository,

    private val attendanceRepository:
    AttendanceJpaRepository,

    private val uuidV7Generator:
    UuidV7Generator
) {

    @Transactional
    fun create(
        congressCode: UUID,
        request: CreateVoteRequest
    ): VoteResponse {

        val attendance =
            attendanceRepository
                .findByCodeAndCongressCodeForUpdate(
                    attendanceCode =
                        request.attendanceCode,

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "ATTENDANCE_NOT_FOUND",

                    message =
                        "Registro de asistencia no encontrado"
                )

        if (
            attendance.status !=
            AttendanceStatus.PRESENT
        ) {
            throw BusinessRuleException(
                errorCode =
                    "ATTENDANCE_NOT_PRESENT",

                message =
                    "Solo se puede votar con una asistencia válida"
            )
        }

        validateScore(
            request.score
        )

        val attendanceId =
            requireNotNull(
                attendance.id
            )

        if (
            voteRepository
                .existsByAttendanceId(
                    attendanceId
                )
        ) {
            throw ConflictException(
                errorCode =
                    "VOTE_ALREADY_EXISTS",

                message =
                    "La asistencia ya tiene una votación registrada"
            )
        }

        val vote =
            VoteJpaEntity(
                code =
                    uuidV7Generator.generate(),

                attendance =
                    attendance,

                score =
                    request.score
            )

        return toResponse(
            voteRepository.save(
                vote
            )
        )
    }

    @Transactional(readOnly = true)
    fun findByCode(
        congressCode: UUID,
        voteCode: UUID
    ): VoteResponse {

        val vote =
            voteRepository
                .findByCodeAndCongressCodeWithDetails(
                    voteCode =
                        voteCode,

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "VOTE_NOT_FOUND",

                    message =
                        "Votación no encontrada"
                )

        return toResponse(
            vote
        )
    }

    @Transactional(readOnly = true)
    fun search(
        congressCode: UUID,
        page: Int,
        size: Int
    ): PageResponse<VoteResponse> {

        val pageable =
            PageRequest.of(
                page,
                size,
                Sort.by(
                    Sort.Direction.DESC,
                    "createdAt"
                )
            )

        val result =
            voteRepository
                .findByCongress(
                    congressCode =
                        congressCode,

                    pageable =
                        pageable
                )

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
        voteCode: UUID,
        request: UpdateVoteRequest
    ): VoteResponse {

        val vote =
            voteRepository
                .findByCodeAndCongressCodeWithDetails(
                    voteCode =
                        voteCode,

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "VOTE_NOT_FOUND",

                    message =
                        "Votación no encontrada"
                )

        /*
         * Si posteriormente la asistencia fue anulada,
         * no permitimos modificar la votación mientras
         * la asistencia no vuelva a PRESENT.
         */
        if (
            vote.attendance.status !=
            AttendanceStatus.PRESENT
        ) {
            throw BusinessRuleException(
                errorCode =
                    "ATTENDANCE_NOT_PRESENT",

                message =
                    "No se puede modificar la votación porque la asistencia no está activa"
            )
        }

        validateScore(
            request.score
        )

        vote.score =
            request.score

        return toResponse(
            voteRepository.save(vote)
        )
    }

    private fun validateScore(
        score: Short
    ) {

        if (
            score < 1 ||
            score > 5
        ) {
            throw BusinessRuleException(
                errorCode =
                    "INVALID_VOTE_SCORE",

                message =
                    "La puntuación debe estar entre 1 y 5"
            )
        }
    }

    private fun toResponse(
        vote: VoteJpaEntity
    ): VoteResponse {

        val attendance =
            vote.attendance

        val registration =
            attendance.presentationRegistration

        val participantCongress =
            registration.participantCongress

        val participant =
            participantCongress.participant

        val person =
            participant.person

        val session =
            registration.presentationSession

        val presentation =
            session.presentation

        val location =
            session.location

        val block =
            registration.timeBlock

        val day =
            block.conferenceDay

        val fullName =
            listOfNotNull(
                person.names,
                person.paternalSurname,
                person.maternalSurname
            )
                .joinToString(" ")

        return VoteResponse(
            code =
                vote.code,

            score =
                vote.score,

            createdAt =
                vote.createdAt,

            updatedAt =
                vote.updatedAt,

            attendance =
                VoteResponse
                    .AttendanceSummary(

                        code =
                            attendance.code,

                        attendedAt =
                            attendance.attendedAt,

                        participant =
                            VoteResponse
                                .ParticipantSummary(

                                    participantCongressCode =
                                        participantCongress.code,

                                    participantCode =
                                        participant.code,

                                    fullName =
                                        fullName,

                                    documentNumber =
                                        person.documentNumber
                                ),

                        presentation =
                            VoteResponse
                                .PresentationSummary(

                                    sessionCode =
                                        session.code,

                                    presentationCode =
                                        presentation.code,

                                    title =
                                        presentation.title,

                                    locationCode =
                                        location.code,

                                    locationName =
                                        location.name
                                ),

                        timeBlock =
                            VoteResponse
                                .TimeBlockSummary(

                                    code =
                                        block.code,

                                    date =
                                        day.date,

                                    startTime =
                                        block.startTime,

                                    endTime =
                                        block.endTime
                                )
                    )
        )
    }
}