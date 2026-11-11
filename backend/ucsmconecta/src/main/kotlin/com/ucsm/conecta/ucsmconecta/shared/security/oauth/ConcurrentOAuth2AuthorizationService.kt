package com.ucsm.conecta.ucsmconecta.shared.security.oauth

import org.springframework.security.oauth2.core.OAuth2AccessToken
import org.springframework.security.oauth2.core.OAuth2RefreshToken
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames
import org.springframework.security.oauth2.core.oidc.OidcIdToken
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationCode
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType
import java.util.concurrent.ConcurrentHashMap

/**
 * Reemplaza a InMemoryOAuth2AuthorizationService, que con muchos inicios de sesión simultáneos
 * descarta las autorizaciones pendientes por encima de 100 y falla con ConcurrentModificationException.
 *
 * shortcut: vive en memoria (los tokens se pierden al reiniciar, igual que antes); persistirlos en BD
 * exigiría serializar CustomUserDetails, que lleva el hash de la contraseña.
 */
class ConcurrentOAuth2AuthorizationService : OAuth2AuthorizationService {

    private val authorizations = ConcurrentHashMap<String, OAuth2Authorization>()

    override fun save(authorization: OAuth2Authorization) {
        authorizations[authorization.id] = authorization
    }

    override fun remove(authorization: OAuth2Authorization) {
        authorizations.remove(authorization.id)
    }

    override fun findById(id: String): OAuth2Authorization? = authorizations[id]

    override fun findByToken(token: String, tokenType: OAuth2TokenType?): OAuth2Authorization? =
        authorizations.values.firstOrNull { matches(it, token, tokenType) }

    private fun matches(a: OAuth2Authorization, token: String, type: OAuth2TokenType?): Boolean {
        val byState = a.getAttribute<String>(OAuth2ParameterNames.STATE) == token
        val byCode = a.getToken(OAuth2AuthorizationCode::class.java)?.token?.tokenValue == token
        val byAccess = a.getToken(OAuth2AccessToken::class.java)?.token?.tokenValue == token
        val byRefresh = a.getToken(OAuth2RefreshToken::class.java)?.token?.tokenValue == token
        val byId = a.getToken(OidcIdToken::class.java)?.token?.tokenValue == token
        return when (type?.value) {
            null -> byState || byCode || byAccess || byRefresh || byId
            OAuth2ParameterNames.STATE -> byState
            OAuth2ParameterNames.CODE -> byCode
            OAuth2ParameterNames.ACCESS_TOKEN -> byAccess
            OAuth2ParameterNames.REFRESH_TOKEN -> byRefresh
            OidcParameterNamesId -> byId
            else -> false
        }
    }

    private companion object {
        const val OidcParameterNamesId = "id_token"
    }
}
