package com.ucsm.conecta.ucsmconecta.shared.exception

import org.springframework.http.HttpStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GlobalExceptionHandlerTest {

    @Test
    fun `un estatico inexistente responde 404 sin cuerpo en vez de 500`() {
        val response = GlobalExceptionHandler().handleNoResource()
        assertEquals(HttpStatus.NOT_FOUND, response.statusCode)
        assertNull(response.body)
    }
}
