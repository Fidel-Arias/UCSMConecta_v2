package com.ucsm.conecta.ucsmconecta.shared.security.login

import com.ucsm.conecta.ucsmconecta.shared.security.CustomUserDetails
import org.springframework.security.authentication.CredentialsExpiredException
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.authentication.dao.DaoAuthenticationProvider
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.crypto.password.PasswordEncoder

/**
 * Verifica la contraseña como siempre y, si es correcta pero es el DNI de la persona (la contraseña inicial de toda cuenta
 * nueva), NO completa el inicio de sesión: lanza CredentialsExpiredException. Así nunca se emite sesión ni token con la
 * contraseña inicial, y el cliente (apps, portal, panel) manda a la persona a cambiarla antes de entrar.
 */
class DefaultPasswordAuthenticationProvider(
    userDetailsService: UserDetailsService,
    encoder: PasswordEncoder
) : DaoAuthenticationProvider(userDetailsService) {

    init {
        setPasswordEncoder(encoder)
    }

    override fun additionalAuthenticationChecks(userDetails: UserDetails, authentication: UsernamePasswordAuthenticationToken) {
        super.additionalAuthenticationChecks(userDetails, authentication) // BadCredentialsException si no coincide
        val presented = authentication.credentials?.toString().orEmpty()
        if (userDetails is CustomUserDetails && DefaultPassword.isDefault(presented, userDetails.documentNumber)) {
            throw CredentialsExpiredException(DefaultPassword.CHANGE_REQUIRED)
        }
    }
}

object DefaultPassword {
    const val CHANGE_REQUIRED = "password-change-required"

    /** La contraseña inicial de una cuenta es el número de documento, tal cual. */
    fun isDefault(password: String, documentNumber: String): Boolean =
        documentNumber.isNotBlank() && password == documentNumber
}
