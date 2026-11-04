package com.ucsm.conecta.ucsmconecta.shared.security

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.convert.converter.Converter
import org.springframework.security.authentication.AbstractAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken

@Configuration
class JwtAuthenticationConfig {

    @Bean
    fun jwtAuthenticationConverter():
            Converter<Jwt, AbstractAuthenticationToken> {

        return Converter { jwt ->

            val authorities =
                mutableSetOf<SimpleGrantedAuthority>()

            val scopeClaim =
                jwt.claims["scope"]

            when (scopeClaim) {

                is String -> {
                    scopeClaim
                        .split(" ")
                        .filter { it.isNotBlank() }
                        .forEach { scope ->

                            authorities.add(
                                SimpleGrantedAuthority(
                                    "SCOPE_$scope"
                                )
                            )
                        }
                }

                is Collection<*> -> {
                    scopeClaim
                        .filterIsInstance<String>()
                        .forEach { scope ->

                            authorities.add(
                                SimpleGrantedAuthority(
                                    "SCOPE_$scope"
                                )
                            )
                        }
                }
            }

            jwt.getClaimAsStringList("roles")
                ?.forEach { role ->

                    authorities.add(
                        SimpleGrantedAuthority(
                            "ROLE_$role"
                        )
                    )
                }

            JwtAuthenticationToken(
                jwt,
                authorities,
                jwt.subject!!
            )
        }
    }
}