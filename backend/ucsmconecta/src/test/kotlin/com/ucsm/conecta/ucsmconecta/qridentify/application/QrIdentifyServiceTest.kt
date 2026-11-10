package com.ucsm.conecta.ucsmconecta.qridentify.application

import com.ucsm.conecta.ucsmconecta.qridentify.infraestructure.QrIdentifyRepository
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class QrIdentifyServiceTest {

    private val repository = mock(QrIdentifyRepository::class.java)
    private val service = QrIdentifyService(repository)

    @Test
    fun `el token se busca por su SHA-256, sin espacios alrededor`() {
        val keys = QrIdentifyService.lookupKeys("  abc  ")
        // sha256("abc")
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", keys.tokenHash)
        assertNull(keys.registrationCode)
    }

    @Test
    fun `un UUID tambien se busca como codigo de inscripcion`() {
        val id = UUID.randomUUID()
        assertEquals(id, QrIdentifyService.lookupKeys(id.toString()).registrationCode)
    }

    @Test
    fun `devuelve solo el nombre del dueño`() {
        val keys = QrIdentifyService.lookupKeys("token-de-prueba")
        `when`(repository.findFullName(keys.tokenHash, null)).thenReturn("Ana Pérez Quispe")

        assertEquals("Ana Pérez Quispe", service.identify("token-de-prueba").fullName)
    }

    @Test
    fun `un QR desconocido responde no encontrado`() {
        assertFailsWith<ResourceNotFoundException> { service.identify("no-existe") }
    }
}
