package com.ucsm.conecta.ucsmconecta.shared.security.authorization

import com.ucsm.conecta.ucsmconecta.shared.security.CustomUserDetails
import org.springframework.security.core.Authentication
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class AuthenticatedUserResolver {

    fun getUserCode(
        authentication: Authentication
    ): UUID {

        return when (
            val principal = authentication.principal
        ) {

            is CustomUserDetails -> {
                principal.userCode
            }

            is Jwt -> {
                try {
                    UUID.fromString(
                        principal.subject
                    )
                } catch (
                    ex: IllegalArgumentException
                ) {
                    throw IllegalStateException(
                        "Subject de autenticación inválido"
                    )
                }
            }

            else -> {
                throw IllegalStateException(
                    "Tipo de autenticación no soportado"
                )
            }
        }
    }
}