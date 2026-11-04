package com.ucsm.conecta.ucsmconecta.shared.security.oauth

import com.ucsm.conecta.ucsmconecta.shared.security.CustomUserDetails
import org.springframework.security.core.Authentication
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.oauth2.core.oidc.endpoint.OidcParameterNames
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenCustomizer

@Configuration
class OAuthTokenCustomizer {

    @Bean
    fun jwtTokenCustomizer():
            OAuth2TokenCustomizer<JwtEncodingContext> {

        return OAuth2TokenCustomizer { context ->

            val authentication =
                context.getPrincipal<Authentication>()

            val principal =
                authentication!!.principal

            if (principal !is CustomUserDetails) {
                return@OAuth2TokenCustomizer
            }

            /*
             * Usamos el UUID público del usuario como subject.
             *
             * Nunca exponemos user_account.id.
             */
            context.claims
                .subject(
                    principal.userCode.toString()
                )

            when (context.tokenType) {

                OAuth2TokenType.ACCESS_TOKEN -> {

                    /*
                     * El access token necesita información
                     * de autorización para nuestra API.
                     */
                    context.claims.claim(
                        "roles",
                        principal.roles.sorted()
                    )
                }

                else -> {

                    /*
                     * ID Token OIDC.
                     */
                    if (
                        context.tokenType.value ==
                        OidcParameterNames.ID_TOKEN
                    ) {

                        context.claims.claim(
                            "name",
                            principal.fullName()
                        )

                        principal.email?.let {
                            context.claims.claim(
                                "email",
                                it
                            )
                        }
                    }
                }
            }
        }
    }
}