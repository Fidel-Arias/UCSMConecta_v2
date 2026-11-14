package com.ucsm.conecta.ucsmconecta.shared.security.oauth

import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpHeaders
import org.springframework.security.authentication.AuthenticationProvider
import org.springframework.security.core.Authentication
import org.springframework.security.oauth2.core.AuthorizationGrantType
import org.springframework.security.oauth2.core.ClientAuthenticationMethod
import org.springframework.security.oauth2.core.OAuth2AuthenticationException
import org.springframework.security.oauth2.core.OAuth2Error
import org.springframework.security.oauth2.core.OAuth2ErrorCodes
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2ClientAuthenticationToken
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository
import org.springframework.security.web.authentication.AuthenticationConverter

/**
 * Spring solo autentica a un cliente público cuando trae el code_verifier de PKCE, o sea al canjear el código.
 * Al renovar con refresh_token no hay verifier y la petición se rechaza (302 al login): la app nunca podría renovar.
 *
 * Estas dos piezas autentican al cliente público (sin secreto, solo client_id) únicamente para grant_type=refresh_token.
 * Es aceptable porque el refresh token rota en cada uso (reuseRefreshTokens = false) y está atado al cliente.
 */
class PublicClientRefreshConverter : AuthenticationConverter {

    override fun convert(request: HttpServletRequest): Authentication? {
        if (request.method != "POST") return null
        if (request.getParameter(OAuth2ParameterNames.GRANT_TYPE) != AuthorizationGrantType.REFRESH_TOKEN.value) return null
        // con secreto o cabecera Authorization, lo atienden los autenticadores normales
        if (request.getHeader(HttpHeaders.AUTHORIZATION) != null) return null
        if (request.getParameter(OAuth2ParameterNames.CLIENT_SECRET) != null) return null
        val clientId = request.getParameter(OAuth2ParameterNames.CLIENT_ID)?.takeIf { it.isNotBlank() } ?: return null
        val extra = mapOf<String, Any>(OAuth2ParameterNames.GRANT_TYPE to AuthorizationGrantType.REFRESH_TOKEN.value)
        return OAuth2ClientAuthenticationToken(clientId, ClientAuthenticationMethod.NONE, null, extra)
    }
}

class PublicClientRefreshProvider(private val clients: RegisteredClientRepository) : AuthenticationProvider {

    override fun authenticate(authentication: Authentication): Authentication? {
        val token = authentication as OAuth2ClientAuthenticationToken
        if (token.clientAuthenticationMethod != ClientAuthenticationMethod.NONE) return null
        if (token.additionalParameters[OAuth2ParameterNames.GRANT_TYPE] != AuthorizationGrantType.REFRESH_TOKEN.value) return null

        val client = clients.findByClientId(token.principal as String)
        if (client == null ||
            ClientAuthenticationMethod.NONE !in client.clientAuthenticationMethods ||
            AuthorizationGrantType.REFRESH_TOKEN !in client.authorizationGrantTypes
        ) {
            throw OAuth2AuthenticationException(OAuth2Error(OAuth2ErrorCodes.INVALID_CLIENT))
        }
        return OAuth2ClientAuthenticationToken(client, ClientAuthenticationMethod.NONE, null)
    }

    override fun supports(authentication: Class<*>): Boolean =
        OAuth2ClientAuthenticationToken::class.java.isAssignableFrom(authentication)
}
