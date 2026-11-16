package com.ucsm.conecta.ucsmconecta.shared.exception

import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.web.HttpMediaTypeNotSupportedException
import org.springframework.web.HttpRequestMethodNotSupportedException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GlobalExceptionHandlerTest {

    private val handler = GlobalExceptionHandler()

    @Test
    fun `un estatico inexistente responde 404 sin cuerpo en vez de 500`() {
        val response = handler.handleNoResource()
        assertEquals(HttpStatus.NOT_FOUND, response.statusCode)
        assertNull(response.body)
    }

    @Test
    fun `un metodo no permitido responde 405 con los metodos permitidos, no 500`() {
        val ex = HttpRequestMethodNotSupportedException("DELETE", listOf("GET", "POST"))
        val response = handler.handleUnexpected(ex, MockHttpServletRequest("DELETE", "/api/v2/me"))
        assertEquals(HttpStatus.METHOD_NOT_ALLOWED, response.statusCode)
        assertTrue(response.headers.allow.map { it.name() }.containsAll(listOf("GET", "POST")))
    }

    @Test
    fun `un tipo de contenido no soportado responde 415, no 500`() {
        val ex = HttpMediaTypeNotSupportedException(MediaType.TEXT_XML, listOf(MediaType.APPLICATION_JSON))
        val response = handler.handleUnexpected(ex, MockHttpServletRequest("POST", "/api/v2/me/comments"))
        assertEquals(HttpStatus.UNSUPPORTED_MEDIA_TYPE, response.statusCode)
    }

    @Test
    fun `un error inesperado sigue siendo 500 y no revela su mensaje`() {
        val response = handler.handleUnexpected(IllegalStateException("detalle interno secreto"), MockHttpServletRequest("GET", "/api/x"))
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.statusCode)
        assertFalse(response.body.toString().contains("detalle interno secreto"))
    }
}
