package com.ucsm.conecta.ucsmconecta.shared.security.login

import org.mockito.Mockito.mock
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.authentication.BadCredentialsException
import org.springframework.security.authentication.DisabledException
import org.springframework.security.authentication.LockedException
import org.springframework.security.core.AuthenticationException
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals

class LoginFailureHandlerTest {

    private val attempts = mock(LoginAttemptService::class.java)
    private val handler = LoginFailureHandler(attempts)

    private fun fail(exception: AuthenticationException, username: String = "ana@ucsm.edu.pe"): Pair<MockHttpServletRequest, MockHttpServletResponse> {
        val request = MockHttpServletRequest("POST", "/login").also { it.setParameter("username", username) }
        val response = MockHttpServletResponse()
        handler.onAuthenticationFailure(request, response, exception)
        return request to response
    }

    @Test
    fun `contrasena incorrecta lleva al login con error y cuenta el intento`() {
        `when`(attempts.recordFailure("ana@ucsm.edu.pe")).thenReturn(false)
        assertEquals("/login?error=true", fail(BadCredentialsException("x")).second.redirectedUrl)
        verify(attempts).recordFailure("ana@ucsm.edu.pe")
    }

    @Test
    fun `el quinto fallo avisa del bloqueo`() {
        `when`(attempts.recordFailure("ana@ucsm.edu.pe")).thenReturn(true)
        assertEquals("/login?locked=true", fail(BadCredentialsException("x")).second.redirectedUrl)
    }

    @Test
    fun `una cuenta ya bloqueada muestra el aviso sin sumar mas intentos`() {
        assertEquals("/login?locked=true", fail(LockedException("x")).second.redirectedUrl)
        verifyNoInteractions(attempts)
    }

    @Test
    fun `contrasena igual al DNI guarda el usuario en la sesion y va a la pagina de cambio`() {
        val code = UUID.randomUUID()
        val (request, response) = fail(PasswordChangeRequiredException(code))
        assertEquals("/password/change", response.redirectedUrl)
        assertEquals(code, request.session!!.getAttribute(PasswordChangeController.SESSION_KEY))
        verify(attempts).recordSuccess(code) // acerto la contrasena: se reinicia el contador
    }

    @Test
    fun `otros fallos, como cuenta desactivada, van al login con error`() {
        assertEquals("/login?error=true", fail(DisabledException("x")).second.redirectedUrl)
    }
}
