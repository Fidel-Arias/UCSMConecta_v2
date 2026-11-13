package com.ucsm.conecta.ucsmconecta.shared.security.login

import com.ucsm.conecta.ucsmconecta.shared.security.CustomUserDetails
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.authentication.dao.DaoAuthenticationProvider
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService

/**
 * Igual que DaoAuthenticationProvider, pero si la contraseña es correcta y resulta ser el DNI del propio
 * usuario (la contraseña inicial de todos) no deja entrar: exige cambiarla. Como no se crea sesión autenticada,
 * no hay forma de saltarse el cambio yendo directo a otra ruta.
 */
class DniPasswordAwareAuthenticationProvider(userDetailsService: UserDetailsService) :
    DaoAuthenticationProvider(userDetailsService) {

    override fun additionalAuthenticationChecks(userDetails: UserDetails, authentication: UsernamePasswordAuthenticationToken) {
        super.additionalAuthenticationChecks(userDetails, authentication) // BadCredentialsException si no coincide
        if (userDetails is CustomUserDetails && authentication.credentials?.toString() == userDetails.documentNumber) {
            throw PasswordChangeRequiredException(userDetails.userCode)
        }
    }
}
