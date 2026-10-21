package com.ucsm.conecta.ucsmconecta.shared.security

import com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence.CongressUserRoleJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence.UserRoleJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Service
import java.time.Instant

@Service
class CustomUserDetailsService(
    private val userRepository: UserAccountJpaRepository,
    private val userRoleRepository: UserRoleJpaRepository,
    private val congressUserRoleRepository: CongressUserRoleJpaRepository
) : UserDetailsService {

    override fun loadUserByUsername(
        username: String
    ): UserDetails {

        val identifier = username.trim()

        val user = userRepository.findByIdentifier(identifier)
            ?: throw UsernameNotFoundException(
                "Credenciales inválidas"
            )

        val person = user.person

        if (!user.isActive || !person.isActive) {
            throw UsernameNotFoundException(
                "Credenciales inválidas"
            )
        }

        val userId = requireNotNull(user.id)

        val globalRoles = userRoleRepository
            .findActiveRolesByUserId(userId)
            .map { it.role.roleKey.removePrefix("ROLE_") }
            .toSet()

        val congressRoles = congressUserRoleRepository
            .findActiveByUserId(userId)
            .map { it.role.roleKey.removePrefix("ROLE_") }
            .toSet()

        val roles = (globalRoles + congressRoles).toSet()

        val locked =
            user.lockedUntil?.isAfter(Instant.now()) == true

        return CustomUserDetails(
            userCode = user.code,
            personCode = person.code,

            email = person.email,
            documentNumber = person.documentNumber,

            names = person.names,
            paternalSurname = person.paternalSurname,
            maternalSurname = person.maternalSurname,

            identifier =
                person.email
                    ?: person.documentNumber,

            passwordHash = user.passwordHash,

            enabled = user.isActive && person.isActive,

            accountNonLocked = !locked,

            roles = roles
        )
    }
}