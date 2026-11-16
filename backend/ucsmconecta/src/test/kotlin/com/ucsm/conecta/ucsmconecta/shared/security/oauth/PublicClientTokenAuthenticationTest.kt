package com.ucsm.conecta.ucsmconecta.shared.security.oauth

import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.security.oauth2.core.AuthorizationGrantType
import org.springframework.security.oauth2.core.ClientAuthenticationMethod
import org.springframework.security.oauth2.core.OAuth2AuthenticationException
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2ClientAuthenticationToken
import org.springframework.security.oauth2.server.authorization.client.InMemoryRegisteredClientRepository
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient
import org.springframework.security.oauth2.server.authorization.token.DefaultOAuth2TokenContext
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PublicClientTokenAuthenticationTest {

    private val publicClient = RegisteredClient.withId("c1").clientId("app")
        .clientAuthenticationMethod(ClientAuthenticationMethod.NONE)
        .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
        .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
        .redirectUri("app://cb")
        .tokenSettings(org.springframework.security.oauth2.server.authorization.settings.TokenSettings.builder().refreshTokenTimeToLive(Duration.ofDays(7)).build())
        .build()
    private val repo = InMemoryRegisteredClientRepository(publicClient)

    private fun request(vararg params: Pair<String, String>) = MockHttpServletRequest("POST", "/oauth2/token").also { r ->
        params.forEach { (k, v) -> r.setParameter(k, v) }
    }

    @Test
    fun `solo toma peticiones refresh_token con client_id y sin secreto`() {
        val converter = PublicClientTokenConverter()
        assertNotNull(converter.convert(request("grant_type" to "refresh_token", "client_id" to "app")))
        assertNull(converter.convert(request("grant_type" to "authorization_code", "client_id" to "app")))
        assertNull(converter.convert(request("grant_type" to "refresh_token", "client_id" to "app", "client_secret" to "s")))
        assertNull(converter.convert(request("grant_type" to "refresh_token")))
    }

    @Test
    fun `tambien toma la revocacion de tokens (cerrar sesion) del cliente publico sin secreto`() {
        val converter = PublicClientTokenConverter()
        val revoke = MockHttpServletRequest("POST", "/oauth2/revoke").also { it.requestURI = "/oauth2/revoke"; it.setParameter("client_id", "app"); it.setParameter("token", "t") }
        assertNotNull(converter.convert(revoke))
        // con secreto la atiende el autenticador normal; y otras rutas no se tocan
        revoke.setParameter("client_secret", "s")
        assertNull(converter.convert(revoke))
        val other = MockHttpServletRequest("POST", "/oauth2/introspect").also { it.requestURI = "/oauth2/introspect"; it.setParameter("client_id", "app") }
        assertNull(converter.convert(other))
        val provider = PublicClientTokenProvider(repo)
        val ok = provider.authenticate(converter.convert(MockHttpServletRequest("POST", "/oauth2/revoke").also { it.requestURI = "/oauth2/revoke"; it.setParameter("client_id", "app") })!!)
        assertTrue(ok!!.isAuthenticated)
    }

    @Test
    fun `autentica al cliente publico y rechaza clientes desconocidos`() {
        val provider = PublicClientTokenProvider(repo)
        val ok = provider.authenticate(PublicClientTokenConverter().convert(request("grant_type" to "refresh_token", "client_id" to "app"))!!) as OAuth2ClientAuthenticationToken
        assertTrue(ok.isAuthenticated)
        assertEquals("app", ok.registeredClient!!.clientId)
        assertFailsWith<OAuth2AuthenticationException> {
            provider.authenticate(PublicClientTokenConverter().convert(request("grant_type" to "refresh_token", "client_id" to "otro"))!!)
        }
    }

    @Test
    fun `el generador emite refresh token al cliente publico con la vigencia configurada`() {
        val context = DefaultOAuth2TokenContext.builder().registeredClient(publicClient)
            .tokenType(OAuth2TokenType.REFRESH_TOKEN).authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE).build()
        val token = PublicClientRefreshTokenGenerator().generate(context)!!
        assertEquals(Duration.ofDays(7), Duration.between(token.issuedAt, token.expiresAt))
        assertNull(PublicClientRefreshTokenGenerator().generate(
            DefaultOAuth2TokenContext.builder().registeredClient(publicClient).tokenType(OAuth2TokenType.ACCESS_TOKEN)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE).build()))
    }
}
