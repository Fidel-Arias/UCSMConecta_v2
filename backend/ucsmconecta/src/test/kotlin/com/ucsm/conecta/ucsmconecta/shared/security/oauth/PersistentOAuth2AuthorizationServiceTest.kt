package com.ucsm.conecta.ucsmconecta.shared.security.oauth

import com.ucsm.conecta.ucsmconecta.shared.security.CustomUserDetails
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.security.oauth2.core.AuthorizationGrantType
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient
import java.security.Principal
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class PersistentOAuth2AuthorizationServiceTest {

    private val client = RegisteredClient.withId("c1").clientId("app")
        .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
        .redirectUri("app://cb").build()

    private val user = CustomUserDetails(
        UUID.randomUUID(), UUID.randomUUID(), "a@x.pe", "12345678", "Ana", "Perez", null,
        "a@x.pe", "HASH-SECRETO", true, true, setOf("ADMIN")
    )

    private val delegate = mock(OAuth2AuthorizationService::class.java)
    private val users = mock(UserDetailsService::class.java)
    private val encoder = mock(org.springframework.security.crypto.password.PasswordEncoder::class.java)
    private val service = PersistentOAuth2AuthorizationService(delegate, users, encoder)

    private fun authorization(): OAuth2Authorization =
        OAuth2Authorization.withRegisteredClient(client).principalName("a@x.pe")
            .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
            .attribute(Principal::class.java.name, UsernamePasswordAuthenticationToken.authenticated(user, null, user.authorities))
            .build()

    @Test
    fun `al guardar no se envia el usuario con su contrasena sino solo su nombre`() {
        service.save(authorization())
        val saved = ArgumentCaptor.forClass(OAuth2Authorization::class.java)
        verify(delegate).save(saved.capture())
        val principal = saved.value.getAttribute<UsernamePasswordAuthenticationToken>(Principal::class.java.name)!!
        assertEquals("a@x.pe", principal.principal)
        assertNull(principal.credentials)
    }

    @Test
    fun `al leer se vuelve a cargar el usuario de la BD con sus roles actuales`() {
        val stored = OAuth2Authorization.from(authorization())
            .attribute(Principal::class.java.name, UsernamePasswordAuthenticationToken.authenticated("a@x.pe", null, emptyList())).build()
        `when`(delegate.findByToken("rt", null)).thenReturn(stored)
        `when`(users.loadUserByUsername("a@x.pe")).thenReturn(user)

        val found = service.findByToken("rt", null)!!
        val principal = found.getAttribute<UsernamePasswordAuthenticationToken>(Principal::class.java.name)!!
        assertSame(user, principal.principal)
        assertTrue(principal.authorities.any { it.authority == "ROLE_ADMIN" })
    }

    @Test
    fun `una cuenta desactivada ya no puede usar su autorizacion`() {
        `when`(delegate.findByToken("rt", null)).thenReturn(authorization())
        `when`(users.loadUserByUsername("a@x.pe")).thenThrow(UsernameNotFoundException("x"))
        assertNull(service.findByToken("rt", null))
    }

    @Test
    fun `al renovar, una cuenta que aun usa el DNI como contrasena debe volver a iniciar sesion`() {
        `when`(delegate.findByToken("rt", OAuth2TokenType.REFRESH_TOKEN)).thenReturn(authorization())
        `when`(users.loadUserByUsername("a@x.pe")).thenReturn(user)
        `when`(encoder.matches("12345678", user.password)).thenReturn(true) // la contraseña guardada es el DNI
        assertNull(service.findByToken("rt", OAuth2TokenType.REFRESH_TOKEN))
    }

    @Test
    fun `al renovar, una cuenta con contrasena propia sigue renovando`() {
        `when`(delegate.findByToken("rt", OAuth2TokenType.REFRESH_TOKEN)).thenReturn(authorization())
        `when`(users.loadUserByUsername("a@x.pe")).thenReturn(user)
        `when`(encoder.matches("12345678", user.password)).thenReturn(false)
        assertSame(user, service.findByToken("rt", OAuth2TokenType.REFRESH_TOKEN)!!.getAttribute<UsernamePasswordAuthenticationToken>(Principal::class.java.name)!!.principal)
    }

    @Test
    fun `el canje del codigo de autorizacion no paga la comprobacion del DNI (solo la renovacion)`() {
        `when`(delegate.findByToken("code", null)).thenReturn(authorization())
        `when`(users.loadUserByUsername("a@x.pe")).thenReturn(user)
        service.findByToken("code", null)
        org.mockito.Mockito.verifyNoInteractions(encoder)
    }
}
