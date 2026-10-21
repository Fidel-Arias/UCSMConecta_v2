package com.ucsm.conecta.ucsmconecta.auth.application

import com.ucsm.conecta.ucsmconecta.auth.api.dto.CurrentUserResponse
import com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence.CongressJpaEntity
import com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence.CongressUserRoleJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence.UserRoleJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.security.CustomUserDetails
import org.springframework.transaction.annotation.Transactional
import org.springframework.security.core.Authentication
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class CurrentUserService(
    private val userAccountRepository: UserAccountJpaRepository,
    private val userRoleRepository: UserRoleJpaRepository,
    private val congressUserRoleRepository: CongressUserRoleJpaRepository
) {

    @Transactional(readOnly = true)
    fun getCurrentUser(
        authentication: Authentication
    ): CurrentUserResponse {

        return when (
            val principal = authentication.principal
        ) {

            is CustomUserDetails -> {
                fromSession(principal)
            }

            is Jwt -> {
                fromJwt(principal)
            }

            else -> {
                throw IllegalStateException(
                    "Tipo de autenticación no soportado"
                )
            }
        }
    }

    private fun fromSession(
        user: CustomUserDetails
    ): CurrentUserResponse {

        return CurrentUserResponse(
            userCode = user.userCode,
            personCode = user.personCode,
            email = user.email,
            documentNumber = user.documentNumber,
            fullName = user.fullName(),
            roles = user.roles
        )
    }

    private fun fromJwt(
        jwt: Jwt
    ): CurrentUserResponse {

        val userCode = try {
            UUID.fromString(jwt.subject)
        } catch (ex: IllegalArgumentException) {
            throw IllegalStateException(
                "Subject OAuth2 inválido"
            )
        }

        val user =
            userAccountRepository
                .findByCodeWithPerson(userCode)
                ?: throw IllegalStateException(
                    "Usuario autenticado no encontrado"
                )

        val person = user.person

        if (!user.isActive || !person.isActive) {
            throw IllegalStateException(
                "Usuario no disponible"
            )
        }

        val userId =
            requireNotNull(user.id)

        val globalRoles = userRoleRepository
            .findActiveRolesByUserId(userId)
            .map { it.role.roleKey.removePrefix("ROLE_") }
            .toSet()

        val congressRoles = congressUserRoleRepository
            .findActiveByUserId(userId)
            .map { it.role.roleKey.removePrefix("ROLE_") }
            .toSet()

        val roles = (globalRoles + congressRoles).toSet()

        val professionalSchool = resolveProfessionalSchool(userId)

        return CurrentUserResponse(
            userCode = user.code,
            personCode = person.code,
            email = person.email,
            documentNumber = person.documentNumber,
            fullName = listOfNotNull(
                person.names,
                person.paternalSurname,
                person.maternalSurname
            ).joinToString(" "),
            roles = roles,
            professionalSchool = professionalSchool
        )
    }

    /**
     * Escuela del congreso donde el usuario tiene un rol activo. Si tiene varios, se prefiere un
     * congreso activo y, entre ellos, el más reciente.
     */
    private fun resolveProfessionalSchool(
        userId: Long
    ): CurrentUserResponse.ProfessionalSchoolSummary? {

        val congress = congressUserRoleRepository
            .findActiveByUserId(userId)
            .map { it.congress }
            .sortedWith(
                compareByDescending<CongressJpaEntity> { it.isActive }
                    .thenByDescending { it.id ?: 0L }
            )
            .firstOrNull()
            ?: return null

        val school = congress.professionalSchool

        return CurrentUserResponse.ProfessionalSchoolSummary(
            code = school.code,
            schoolKey = school.schoolKey,
            name = school.name
        )
    }
}