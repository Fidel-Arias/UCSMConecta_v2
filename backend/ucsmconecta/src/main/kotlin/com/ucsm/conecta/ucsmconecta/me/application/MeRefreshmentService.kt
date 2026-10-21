package com.ucsm.conecta.ucsmconecta.me.application

import com.ucsm.conecta.ucsmconecta.me.api.dto.MyRefreshmentResponse
import com.ucsm.conecta.ucsmconecta.participantcongress.infraestructure.persistence.ParticipantCongressJpaRepository
import com.ucsm.conecta.ucsmconecta.refreshment.infraestructure.persistence.RefreshmentJpaEntity
import com.ucsm.conecta.ucsmconecta.refreshment.infraestructure.persistence.RefreshmentJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class MeRefreshmentService(

    private val currentParticipantResolver:
    CurrentParticipantResolver,

    private val participantCongressRepository:
    ParticipantCongressJpaRepository,

    private val refreshmentRepository:
    RefreshmentJpaRepository
) {

    @Transactional(readOnly = true)
    fun findAll(
        congressCode: UUID,
        authentication: Authentication
    ): List<MyRefreshmentResponse> {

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

        return refreshmentRepository
            .findAllByParticipantCongressIdAndCongressCodeWithDetails(
                participantCongressId =
                    requireNotNull(
                        participantCongress.id
                    ),

                congressCode =
                    congressCode
            )
            .map(::toResponse)
    }

    private fun toResponse(
        refreshment: RefreshmentJpaEntity
    ): MyRefreshmentResponse {

        return MyRefreshmentResponse(

            code =
                refreshment.code,

            status =
                refreshment.status,

            deliveredAt =
                refreshment.deliveredAt,

            cancelledAt =
                refreshment.cancelledAt
        )
    }
}