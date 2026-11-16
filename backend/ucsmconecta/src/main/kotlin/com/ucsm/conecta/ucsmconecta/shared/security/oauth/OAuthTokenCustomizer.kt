package com.ucsm.conecta.ucsmconecta.shared.security.oauth

import com.ucsm.conecta.ucsmconecta.shared.security.CustomUserDetails
import org.springframework.beans.factory.annotation.Value
import org.springframework.security.core.Authentication
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.oauth2.core.oidc.endpoint.OidcParameterNames
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenCustomizer
import java.time.Duration
import java.time.Instant

@Configuration
class OAuthTokenCustomizer {

    @Bean
    fun jwtTokenCustomizer(
        @Value("\${app.oauth2.participant-token-hours:24}") participantTokenHours: Long,
        @Value("\${app.oauth2.staff-token-hours:4}") staffTokenHours: Long
    ): OAuth2TokenCustomizer<JwtEncodingContext> {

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
                    // ArrayList y no sorted() a secas: con cero roles Kotlin devuelve su propio EmptyList y el serializador de
                    // las autorizaciones guardadas en BD no sabe leerlo al renovar el token (500 para todo participante sin rol).
                    context.claims.claim(
                        "roles",
                        ArrayList(principal.roles.sorted())
                    )

                    /*
                     * Las apps son clientes públicos (PKCE): el refresh token lo emite PublicClientRefreshTokenGenerator. El token
                     * de acceso largo se conserva por si una app antigua no renueva: iniciar sesión de nuevo (BCrypt) con 700 personas
                     * cada 30 min saturaba el servidor, y los reintentos con el token vencido (/ws, /me) hacían el resto.
                     * Por eso el token dura más: 24 h a participantes y 4 h al personal (que tiene más permisos).
                     * shortcut: un token no se puede revocar antes de que venza; para cerrar todas las sesiones, rotar la
                     * clave (borrar jwk.json y reiniciar).
                     */
                    val isStaff = principal.roles.any { it.removePrefix("ROLE_") in STAFF_ROLES }
                    val hours = if (isStaff) staffTokenHours else participantTokenHours
                    context.claims.expiresAt(Instant.now().plus(Duration.ofHours(hours)))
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

    companion object {
        val STAFF_ROLES = setOf("SUPER_ADMIN", "ADMIN", "ORGANIZER", "ATTENDANCE_STAFF", "REFRESHMENT_STAFF")
    }
}
