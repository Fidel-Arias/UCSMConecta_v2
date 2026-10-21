package com.ucsm.conecta.ucsmconecta.me.application

import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import com.ucsm.conecta.ucsmconecta.participant.infraestructure.persistence.ParticipantJpaEntity
import com.ucsm.conecta.ucsmconecta.participant.infraestructure.persistence.ParticipantJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.shared.security.authorization.AuthenticatedUserResolver
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Component

@Component
class CurrentParticipantResolver(

    private val authenticatedUserResolver:
    AuthenticatedUserResolver,

    private val userAccountRepository:
    UserAccountJpaRepository,

    private val participantRepository:
    ParticipantJpaRepository
) {

    fun resolve(
        authentication: Authentication
    ): ParticipantJpaEntity {

        val userCode =
            authenticatedUserResolver
                .getUserCode(authentication)

        val user =
            userAccountRepository
                .findByCode(userCode)
                ?: throw ResourceNotFoundException(
                    errorCode =
                        "AUTHENTICATED_USER_NOT_FOUND",

                    message =
                        "Usuario autenticado no encontrado"
                )

        if (!user.isActive) {
            throw AccessDeniedException(
                "La cuenta de usuario se encuentra inactiva"
            )
        }

        val person =
            user.person

        if (!person.isActive) {
            throw AccessDeniedException(
                "La persona asociada se encuentra inactiva"
            )
        }

        val personId =
            requireNotNull(
                person.id
            )

        val participant =
            participantRepository
                .findByPersonIdWithDetails(
                    personId
                )
                ?: throw AccessDeniedException(
                    "El usuario autenticado no está registrado como participante"
                )

        if (!participant.isActive) {
            throw AccessDeniedException(
                "El participante se encuentra inactivo"
            )
        }

        return participant
    }
}