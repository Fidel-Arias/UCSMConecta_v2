package com.ucsm.conecta.ucsmconecta.shared.security.oauth

import org.springframework.security.crypto.keygen.Base64StringKeyGenerator
import org.springframework.security.oauth2.core.OAuth2RefreshToken
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenContext
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenGenerator
import java.time.Instant
import java.util.Base64

/**
 * Emite refresh token también a clientes públicos (las apps, PKCE sin secreto).
 *
 * Spring Authorization Server no se lo da por defecto, y sin él la app no puede renovar el token de acceso
 * y obliga a iniciar sesión de nuevo. Es seguro porque el cliente tiene rotación (reuseRefreshTokens = false):
 * cada renovación invalida el token anterior (RFC 9700 §4.14).
 */
class PublicClientRefreshTokenGenerator : OAuth2TokenGenerator<OAuth2RefreshToken> {

    private val keyGenerator = Base64StringKeyGenerator(Base64.getUrlEncoder().withoutPadding(), 96)

    override fun generate(context: OAuth2TokenContext): OAuth2RefreshToken? {
        if (OAuth2TokenType.REFRESH_TOKEN != context.tokenType) return null
        val issuedAt = Instant.now()
        val expiresAt = issuedAt.plus(context.registeredClient.tokenSettings.refreshTokenTimeToLive)
        return OAuth2RefreshToken(keyGenerator.generateKey(), issuedAt, expiresAt)
    }
}
