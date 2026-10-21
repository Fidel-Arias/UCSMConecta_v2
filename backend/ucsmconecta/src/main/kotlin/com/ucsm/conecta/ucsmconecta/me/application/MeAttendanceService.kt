package com.ucsm.conecta.ucsmconecta.me.application

import com.ucsm.conecta.ucsmconecta.attendance.infraestructure.persistence.AttendanceJpaEntity
import com.ucsm.conecta.ucsmconecta.attendance.infraestructure.persistence.AttendanceJpaRepository
import com.ucsm.conecta.ucsmconecta.me.api.dto.MyAttendanceResponse
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class MeAttendanceService(

    private val currentParticipantResolver:
    CurrentParticipantResolver,

    private val participantCongressRepository:
    ParticipantCongressJpaRepository,

    private val attendanceRepository:
    AttendanceJpaRepository
) {

    @Transactional(readOnly = true)
    fun findAll(
        congressCode: UUID,
        authentication: Authentication
    ): List<MyAttendanceResponse> {

        val participant =
            currentParticipantResolver
                .resolve(authentication)

        val participantCongress =
            participantCongressRepository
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

        return attendanceRepository
            .findAllByParticipantCongressIdWithDetails(
                requireNotNull(
                    participantCongress.id
                )
            )
            .map(::toResponse)
    }

    private fun toResponse(
        attendance: AttendanceJpaEntity
    ): MyAttendanceResponse {

        val registration =
            attendance.presentationRegistration

        val session =
            registration.presentationSession

        val presentation =
            session.presentation

        val block =
            registration.timeBlock

        val day =
            block.conferenceDay

        val location =
            session.location

        return MyAttendanceResponse(
            code =
                attendance.code,

            status =
                attendance.status,

            attendedAt =
                attendance.attendedAt,

            cancelledAt =
                attendance.cancelledAt,

            registration =
                MyAttendanceResponse
                    .RegistrationSummary(
                        code =
                            registration.code,

                        session =
                            MyAttendanceResponse
                                .SessionSummary(
                                    code =
                                        session.code,

                                    presentation =
                                        MyAttendanceResponse
                                            .PresentationSummary(
                                                code =
                                                    presentation.code,

                                                title =
                                                    presentation.title
                                            ),

                                    timeBlock =
                                        MyAttendanceResponse
                                            .TimeBlockSummary(
                                                code =
                                                    block.code,

                                                date =
                                                    day.date,

                                                startTime =
                                                    block.startTime,

                                                endTime =
                                                    block.endTime
                                            ),

                                    location =
                                        MyAttendanceResponse
                                            .LocationSummary(
                                                code =
                                                    location.code,

                                                name =
                                                    location.name
                                            )
                                )
                    )
        )
    }
}