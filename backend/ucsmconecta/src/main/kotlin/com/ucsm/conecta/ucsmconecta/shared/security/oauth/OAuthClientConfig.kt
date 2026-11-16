package com.ucsm.conecta.ucsmconecta.shared.security.oauth

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.oauth2.core.AuthorizationGrantType
import org.springframework.security.oauth2.core.ClientAuthenticationMethod
import org.springframework.security.oauth2.core.oidc.OidcScopes
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.oauth2.server.authorization.JdbcOAuth2AuthorizationService
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService
import org.springframework.security.oauth2.server.authorization.client.InMemoryRegisteredClientRepository
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings
import java.time.Duration

@Configuration
class OAuthClientConfig {

    @Bean
    fun oAuth2AuthorizationService(
        authDatabase: AuthDatabase,
        registeredClientRepository: RegisteredClientRepository,
        userDetailsService: UserDetailsService,
        passwordEncoder: PasswordEncoder
    ): OAuth2AuthorizationService =
        PersistentOAuth2AuthorizationService(
            JdbcOAuth2AuthorizationService(authDatabase.jdbc, registeredClientRepository),
            userDetailsService,
            passwordEncoder
        )

    @Bean
    fun registeredClientRepository():
            RegisteredClientRepository {

        val mobileClient =
            RegisteredClient
                .withId(MOBILE_CLIENT_ID) // fijo: las autorizaciones guardadas en BD apuntan a este id y debe sobrevivir a los reinicios

                .clientId("ucsmconecta-mobile")

                /*
                 * Aplicación pública.
                 *
                 * NO utiliza client_secret.
                 * Android/iOS no pueden almacenar secretos
                 * de cliente de forma realmente segura.
                 */
                .clientAuthenticationMethod(
                    ClientAuthenticationMethod.NONE
                )

                /*
                 * OAuth2 Authorization Code
                 */
                .authorizationGrantType(
                    AuthorizationGrantType.AUTHORIZATION_CODE
                )

                /*
                 * Refresh Token
                 */
                .authorizationGrantType(
                    AuthorizationGrantType.REFRESH_TOKEN
                )

                /*
                 * En desarrollo.
                 *
                 * Después colocaremos los schemes reales:
                 * ucsmconecta://oauth/callback
                 */
                .redirectUri(
                    "ucsmconecta://oauth/callback"
                )
                .redirectUri(
                    "ucsmconectamod://oauth/callback"
                )

                /*
                 * OpenID Connect
                 */
                .scope(OidcScopes.OPENID)
                .scope(OidcScopes.PROFILE)
                .scope(OidcScopes.EMAIL)

                /*
                 * Scope de nuestra API
                 */
                .scope("ucsmconecta.api")

                /*
                 * PKCE obligatorio.
                 */
                .clientSettings(
                    ClientSettings.builder()
                        .requireProofKey(true)
                        .requireAuthorizationConsent(false)
                        .build()
                )

                .tokenSettings(
                    TokenSettings.builder()

                        .accessTokenTimeToLive(
                            Duration.ofMinutes(30)
                        )

                        .refreshTokenTimeToLive(
                            Duration.ofDays(7)
                        )

                        /*
                         * Rotación de refresh tokens
                         */
                        .reuseRefreshTokens(false)

                        .build()
                )

                .build()

        return InMemoryRegisteredClientRepository(
            mobileClient
        )
    }

    private companion object {
        const val MOBILE_CLIENT_ID = "ucsmconecta-mobile"
    }
}
