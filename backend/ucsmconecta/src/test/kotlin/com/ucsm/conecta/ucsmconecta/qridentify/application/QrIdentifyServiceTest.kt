package com.ucsm.conecta.ucsmconecta.qridentify.application

import com.ucsm.conecta.ucsmconecta.qridentify.infraestructure.QrIdentifyRepository
import com.ucsm.conecta.ucsmconecta.qridentify.infraestructure.QrOwner
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.shared.security.authorization.CongressAuthorizationService
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.springframework.security.core.Authentication
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class QrIdentifyServiceTest {

    private val repository = mock(QrIdentifyRepository::class.java)
    private val authorization = mock(CongressAuthorizationService::class.java)
    private val authentication = mock(Authentication::class.java)
    private val service = QrIdentifyService(repository, authorization)

    private val congress = UUID.randomUUID()
    private val keys = QrIdentifyService.lookupKeys("token-de-prueba")

    @Test
    fun `el token se busca por su SHA-256, sin espacios alrededor`() {
        val k = QrIdentifyService.lookupKeys("  abc  ")
        // sha256("abc")
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", k.tokenHash)
        assertNull(k.registrationCode)
    }

    @Test
    fun `un UUID tambien se busca como codigo de inscripcion`() {
        val id = UUID.randomUUID()
        assertEquals(id, QrIdentifyService.lookupKeys(id.toString()).registrationCode)
    }

    @Test
    fun `quien gestiona el congreso del QR recibe solo el nombre`() {
        `when`(repository.findOwner(keys.tokenHash, null)).thenReturn(QrOwner("Ana Pérez Quispe", congress))
        `when`(authorization.canManage(congress, authentication)).thenReturn(true)

        assertEquals("Ana Pérez Quispe", service.identify("token-de-prueba", authentication).fullName)
    }

    @Test
    fun `un administrador de otro congreso recibe lo mismo que si el QR no existiera`() {
        `when`(repository.findOwner(keys.tokenHash, null)).thenReturn(QrOwner("Ana Pérez Quispe", congress))
        `when`(authorization.canManage(congress, authentication)).thenReturn(false)

        assertFailsWith<ResourceNotFoundException> { service.identify("token-de-prueba", authentication) }
    }

    @Test
    fun `un QR desconocido responde no encontrado`() {
        assertFailsWith<ResourceNotFoundException> { service.identify("no-existe", authentication) }
    }
}
