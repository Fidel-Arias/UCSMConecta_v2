package com.ucsm.conecta.ucsmconecta.shared.security.oauth

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.annotation.Order
import org.springframework.core.convert.converter.Converter
import org.springframework.http.MediaType
import org.springframework.security.authentication.AbstractAuthenticationToken
import org.springframework.security.config.Customizer
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.server.authorization.config.annotation.web.configurers.OAuth2AuthorizationServerConfigurer
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher
import org.springframework.web.cors.CorsConfigurationSource

@Configuration
class AuthorizationServerConfig(
    private val jwtAuthenticationConverter: Converter<Jwt, AbstractAuthenticationToken>,
    private val corsConfigurationSource: CorsConfigurationSource,
    private val registeredClientRepository: RegisteredClientRepository,
    @Value("\${app.oauth2.issuer:#{null}}")
    private val issuerUrl: String?
) {

    @Bean
    @Order(1)
    fun authorizationServerSecurityFilterChain(
        http: HttpSecurity
    ): SecurityFilterChain {

        val authorizationServerConfigurer =
            OAuth2AuthorizationServerConfigurer.authorizationServer()

        http
            .securityMatcher(
                authorizationServerConfigurer.endpointsMatcher
            )
            .with(
                authorizationServerConfigurer
            ) { authorizationServer ->
                authorizationServer
                    .oidc(Customizer.withDefaults())
                    .clientAuthentication {
                        it.authenticationConverter(PublicClientRefreshConverter())
                        it.authenticationProvider(PublicClientRefreshProvider(registeredClientRepository))
                    }
            }
            .authorizeHttpRequests {
                it.anyRequest().authenticated()
            }
            .cors {
                it.configurationSource(corsConfigurationSource)
            }
            .exceptionHandling {
                it.defaultAuthenticationEntryPointFor(
                    LoginUrlAuthenticationEntryPoint(
                        "/login"
                    ),
                    MediaTypeRequestMatcher(
                        MediaType.TEXT_HTML
                    )
                )
            }
            .oauth2ResourceServer { resourceServer ->
                resourceServer.jwt { jwt ->
                    jwt.jwtAuthenticationConverter(
                        jwtAuthenticationConverter
                    )
                }
            }

        return http.build()
    }

    @Bean
    fun authorizationServerSettings(): AuthorizationServerSettings {
        val builder = AuthorizationServerSettings.builder()
        if (!issuerUrl.isNullOrBlank()) {
            builder.issuer(issuerUrl)
        }
        return builder.build()
    }
}