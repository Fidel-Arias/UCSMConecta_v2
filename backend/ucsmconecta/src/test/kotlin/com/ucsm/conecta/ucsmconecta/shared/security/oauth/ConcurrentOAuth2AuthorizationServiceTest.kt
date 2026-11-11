package com.ucsm.conecta.ucsmconecta.shared.security.oauth

import org.springframework.security.oauth2.core.AuthorizationGrantType
import org.springframework.security.oauth2.core.OAuth2RefreshToken
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationCode
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient
import java.time.Instant
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ConcurrentOAuth2AuthorizationServiceTest {

    private val client = RegisteredClient.withId("c1").clientId("app")
        .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
        .redirectUri("app://cb").build()

    private fun pending(state: String, code: String? = null): OAuth2Authorization =
        OAuth2Authorization.withRegisteredClient(client)
            .principalName("user").authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
            .attribute(OAuth2ParameterNames.STATE, state)
            .apply {
                if (code != null) token(OAuth2AuthorizationCode(code, Instant.now(), Instant.now().plusSeconds(60)))
            }.build()

    @Test
    fun `busca por state, codigo y refresh token, y respeta el tipo`() {
        val service = ConcurrentOAuth2AuthorizationService()
        val a = OAuth2Authorization.from(pending("st", "code-1"))
            .token(OAuth2RefreshToken("refresh-1", Instant.now(), Instant.now().plusSeconds(60))).build()
        service.save(a)

        assertSame(a, service.findByToken("st", OAuth2TokenType(OAuth2ParameterNames.STATE)))
        assertSame(a, service.findByToken("code-1", OAuth2TokenType(OAuth2ParameterNames.CODE)))
        assertSame(a, service.findByToken("refresh-1", OAuth2TokenType.REFRESH_TOKEN))
        assertSame(a, service.findByToken("refresh-1", null))
        assertNull(service.findByToken("refresh-1", OAuth2TokenType.ACCESS_TOKEN))
        service.remove(a)
        assertNull(service.findById(a.id))
    }

    @Test
    fun `700 autorizaciones pendientes en paralelo se conservan todas y sin errores`() {
        val service = ConcurrentOAuth2AuthorizationService()
        val errors = CopyOnWriteArrayList<Throwable>()
        val pool = Executors.newFixedThreadPool(32)
        repeat(700) { i ->
            pool.execute {
                try {
                    service.save(pending("state-$i", "code-$i"))
                    // lecturas mientras otros hilos siguen guardando (antes: ConcurrentModificationException)
                    service.findByToken("code-$i", OAuth2TokenType(OAuth2ParameterNames.CODE))
                } catch (e: Throwable) {
                    errors.add(e)
                }
            }
        }
        pool.shutdown()
        assertTrue(pool.awaitTermination(30, TimeUnit.SECONDS))

        assertEquals(emptyList(), errors.toList())
        // El servicio original dejaba solo 100 pendientes
        (0 until 700).forEach {
            assertTrue(service.findByToken("code-$it", OAuth2TokenType(OAuth2ParameterNames.CODE)) != null, "falta code-$it")
        }
    }
}
