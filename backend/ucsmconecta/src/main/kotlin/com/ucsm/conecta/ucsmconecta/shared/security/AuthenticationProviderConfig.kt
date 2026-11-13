package com.ucsm.conecta.ucsmconecta.shared.security

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.AuthenticationProvider
import com.ucsm.conecta.ucsmconecta.shared.security.login.DniPasswordAwareAuthenticationProvider
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration
import org.springframework.security.crypto.password.PasswordEncoder

@Configuration
class AuthenticationProviderConfig(
    private val customUserDetailsService: CustomUserDetailsService,
    private val passwordEncoder: PasswordEncoder
) {

    @Bean
    fun authenticationProvider(): AuthenticationProvider {

        val provider =
            DniPasswordAwareAuthenticationProvider(
                customUserDetailsService
            )

        provider.setPasswordEncoder(
            passwordEncoder
        )

        return provider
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