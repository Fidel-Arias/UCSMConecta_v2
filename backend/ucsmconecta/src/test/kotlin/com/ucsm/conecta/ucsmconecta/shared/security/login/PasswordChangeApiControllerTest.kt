package com.ucsm.conecta.ucsmconecta.shared.security.login

import com.ucsm.conecta.ucsmconecta.shared.api.ApiError
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import org.springframework.mock.web.MockHttpServletRequest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PasswordChangeApiControllerTest {

    private val service = mock(PasswordChangeService::class.java)
    private val controller = PasswordChangeApiController(service)
    private val request = MockHttpServletRequest("POST", "/api/v2/auth/change-password")
    private val body = ChangePasswordRequest("ana@ucsm.edu.pe", "12345678", "Segura#2026", "Segura#2026")

    private fun given(result: PasswordChangeService.Result) {
        `when`(service.change("ana@ucsm.edu.pe", "12345678", "Segura#2026", "Segura#2026", "el portal web")).thenReturn(result)
    }

    @Test
    fun `cambio correcto responde 204 sin cuerpo`() {
        given(PasswordChangeService.Result.Changed)
        val r = controller.change(body, request)
        assertEquals(HttpStatus.NO_CONTENT, r.statusCode)
        assertNull(r.body)
    }

    @Test
    fun `credenciales malas responden 400 y no 401, para que la web no lo tome por sesion expirada`() {
        given(PasswordChangeService.Result.InvalidCredentials)
        val r = controller.change(body, request)
        assertEquals(HttpStatus.BAD_REQUEST, r.statusCode)
        assertEquals("INVALID_CURRENT_PASSWORD", (r.body as ApiError).code)
    }

    @Test
    fun `bloqueo responde 429 con el aviso de la espera`() {
        given(PasswordChangeService.Result.Locked)
        val r = controller.change(body, request)
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, r.statusCode)
        assertEquals("ACCOUNT_LOCKED", (r.body as ApiError).code)
        assertEquals(true, (r.body as ApiError).message.contains("Espera 1 minuto"))
    }

    @Test
    fun `reglas incumplidas responden 400 con todos los mensajes juntos`() {
        given(PasswordChangeService.Result.PolicyViolation(listOf("Muy corta.", "No puede ser el DNI.")))
        val r = controller.change(body, request)
        assertEquals(HttpStatus.BAD_REQUEST, r.statusCode)
        assertEquals("PASSWORD_POLICY_VIOLATION", (r.body as ApiError).code)
        assertEquals("Muy corta. No puede ser el DNI.", (r.body as ApiError).message)
    }
}
