package com.ucsm.conecta.ucsmconecta.me.application

import com.ucsm.conecta.ucsmconecta.attendance.domain.AttendanceStatus
import com.ucsm.conecta.ucsmconecta.attendance.infraestructure.persistence.AttendanceJpaRepository
import com.ucsm.conecta.ucsmconecta.me.api.dto.CreateMyVoteRequest
import com.ucsm.conecta.ucsmconecta.me.api.dto.MyVoteResponse
import com.ucsm.conecta.ucsmconecta.me.api.dto.UpdateMyVoteRequest
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaEntity
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.exception.BusinessRuleException
import com.ucsm.conecta.ucsmconecta.shared.exception.ConflictException
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.shared.util.UuidV7Generator
import com.ucsm.conecta.ucsmconecta.vote.infraestructure.persistence.VoteJpaEntity
import com.ucsm.conecta.ucsmconecta.vote.infraestructure.persistence.VoteJpaRepository
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class MeVoteService(

    private val currentParticipantResolver:
    CurrentParticipantResolver,

    private val participantCongressRepository:
    ParticipantCongressJpaRepository,

    private val attendanceRepository:
    AttendanceJpaRepository,

    private val voteRepository:
    VoteJpaRepository,

    private val uuidV7Generator:
    UuidV7Generator
) {

    @Transactional(readOnly = true)
    fun findAll(
        congressCode: UUID,
        authentication: Authentication
    ): List<MyVoteResponse> {

        val pc =
            resolveParticipantCongress(
                congressCode,
                authentication
            )

        return voteRepository
            .findAllByParticipantCongressIdWithDetails(
                requireNotNull(pc.id)
            )
            .map(::toResponse)
    }

    @Transactional
    fun create(
        congressCode: UUID,
        request: CreateMyVoteRequest,
        authentication: Authentication
    ): MyVoteResponse {

        val pc =
            resolveParticipantCongress(
                congressCode,
                authentication
            )

        val pcId =
            requireNotNull(pc.id)

        /*
         * Importante:
         * no buscamos Attendance solamente por code.
         *
         * También exigimos que pertenezca al
         * ParticipantCongress autenticado.
         */
        val attendance =
            attendanceRepository
                .findMyAttendanceWithDetails(
                    attendanceCode =
                        request.attendanceCode,

                    participantCongressId =
                        pcId,

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "MY_ATTENDANCE_NOT_FOUND",

                    message =
                        "Asistencia no encontrada"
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
                    "Esta asistencia ya tiene una votación registrada"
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

    @Transactional
    fun update(
        congressCode: UUID,
        voteCode: UUID,
        request: UpdateMyVoteRequest,
        authentication: Authentication
    ): MyVoteResponse {

        val pc =
            resolveParticipantCongress(
                congressCode,
                authentication
            )

        val vote =
            voteRepository
                .findMyVoteWithDetails(
                    voteCode =
                        voteCode,

                    participantCongressId =
                        requireNotNull(pc.id),

                    congressCode =
                        congressCode
                )
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "MY_VOTE_NOT_FOUND",

                    message =
                        "Votación no encontrada"
                )

        if (
            vote.attendance.status !=
            AttendanceStatus.PRESENT
        ) {
            throw BusinessRuleException(
                errorCode =
                    "ATTENDANCE_NOT_PRESENT",

                message =
                    "No se puede modificar la votación porque la asistencia no está vigente"
            )
        }

        vote.score =
            request.score

        return toResponse(
            voteRepository.save(
                vote
            )
        )
    }

    private fun resolveParticipantCongress(
        congressCode: UUID,
        authentication: Authentication
    ): ParticipantCongressJpaEntity {

        val participant =
            currentParticipantResolver
                .resolve(authentication)

        return participantCongressRepository
            .findByParticipantIdAndCongressCodeWithDetails(
                participantId =
                    requireNotNull(participant.id),

                congressCode =
                    congressCode
            )
            ?: throw ResourceNotFoundException(
                errorCode =
                    "MY_CONGRESS_NOT_FOUND",

                message =
                    "El participante no se encuentra inscrito en este congreso"
            )
    }

    private fun toResponse(
        vote: VoteJpaEntity
    ): MyVoteResponse {

        val attendance =
            vote.attendance

        val session =
            attendance
                .presentationRegistration
                .presentationSession

        val presentation =
            session.presentation

        return MyVoteResponse(
            code =
                vote.code,

            score =
                vote.score,

            createdAt =
                vote.createdAt,

            updatedAt =
                vote.updatedAt,

            attendance =
                MyVoteResponse
                    .AttendanceSummary(
                        code =
                            attendance.code,

                        presentationCode =
                            presentation.code,

                        presentationTitle =
                            presentation.title,

                        sessionCode =
                            session.code
                    )
        )
    }
}