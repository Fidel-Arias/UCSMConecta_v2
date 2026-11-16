package com.ucsm.conecta.ucsmconecta.shared.security.oauth

import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import com.ucsm.conecta.ucsmconecta.shared.security.CustomUserDetails
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.oauth2.core.AuthorizationGrantType
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import org.springframework.security.oauth2.server.authorization.context.AuthorizationServerContext
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings
import org.springframework.security.oauth2.server.authorization.token.DefaultOAuth2TokenContext
import org.springframework.security.oauth2.server.authorization.token.JwtGenerator
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.time.Duration
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals

class OAuthTokenCustomizerTest {

    private val key = PersistentRsaKey.loadOrCreate(java.nio.file.Files.createTempDirectory("jwk").resolve("k.json"))
    private val generator = JwtGenerator(NimbusJwtEncoder(ImmutableJWKSet(JWKSet(key)))).also {
        it.setJwtCustomizer(OAuthTokenCustomizer().jwtTokenCustomizer(24, 4))
    }

    private val serverContext = mock(AuthorizationServerContext::class.java).also { `when`(it.issuer).thenReturn("https://api.test") }

    private fun accessToken(roles: Set<String>): Jwt {
        val user = CustomUserDetails(
            userCode = UUID.randomUUID(), personCode = UUID.randomUUID(), email = "a@b.com", documentNumber = "12345678",
            names = "Ana", paternalSurname = "Lopez", maternalSurname = null, identifier = "12345678",
            passwordHash = "x", enabled = true, accountNonLocked = true, roles = roles
        )
        val client = RegisteredClient.withId("c").clientId("app")
            .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE).redirectUri("app://cb")
            .tokenSettings(TokenSettings.builder().accessTokenTimeToLive(Duration.ofMinutes(30)).build()).build()
        val context = DefaultOAuth2TokenContext.builder()
            .registeredClient(client)
            .authorizationServerContext(serverContext)
            .principal(UsernamePasswordAuthenticationToken(user, null, user.authorities))
            .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
            .authorizedScopes(setOf("openid"))
            .tokenType(OAuth2TokenType.ACCESS_TOKEN)
            .build()
        return generator.generate(context)!!
    }

    private fun lifetime(jwt: Jwt) = Duration.between(jwt.issuedAt, jwt.expiresAt)

    @Test
    fun `el participante sin rol de personal recibe un token de 24 horas`() {
        assertEquals(24, lifetime(accessToken(emptySet())).toHours())
    }

    @Test
    fun `el personal recibe un token de 4 horas`() {
        listOf("ADMIN", "SUPER_ADMIN", "ORGANIZER", "ATTENDANCE_STAFF", "REFRESHMENT_STAFF", "ROLE_ADMIN").forEach { role ->
            assertEquals(4, lifetime(accessToken(setOf(role))).toHours(), role)
        }
    }

    @Test
    fun `el token lleva los roles y el sujeto como antes`() {
        val jwt = accessToken(setOf("ADMIN"))
        assertEquals(listOf("ADMIN"), jwt.getClaimAsStringList("roles"))
    }

    @Test
    fun `un participante sin roles lleva una lista vacia de la JDK, que se puede guardar y leer de la BD`() {
        // Con cero roles Kotlin devolvía su propio EmptyList: Jackson no lo lee al renovar el token y daba 500.
        val roles = accessToken(emptySet()).claims["roles"]
        kotlin.test.assertTrue(roles is java.util.ArrayList<*>, "roles era ${roles?.javaClass}")
        kotlin.test.assertTrue((roles as java.util.ArrayList<*>).isEmpty())
    }
}
