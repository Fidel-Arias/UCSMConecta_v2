package com.ucsm.conecta.ucsmconecta.shared.security

import com.ucsm.conecta.ucsmconecta.shared.security.login.DefaultPasswordAuthenticationProvider
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.AuthenticationProvider
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration
import org.springframework.security.crypto.password.PasswordEncoder

@Configuration
class AuthenticationProviderConfig(
    private val customUserDetailsService: CustomUserDetailsService,
    private val passwordEncoder: PasswordEncoder
) {

    @Bean
    fun authenticationProvider(): AuthenticationProvider {

        // Igual que el DaoAuthenticationProvider de siempre, pero una contraseña igual al DNI obliga a cambiarla
        return DefaultPasswordAuthenticationProvider(
            customUserDetailsService,
            passwordEncoder
        )
    }

    @Bean
    fun authenticationManager(
        authenticationConfiguration:
        AuthenticationConfiguration
    ): AuthenticationManager {

        return authenticationConfiguration
            .authenticationManager
    }
}