package com.ucsm.conecta.ucsmconecta.credentialmail.application

import jakarta.mail.AuthenticationFailedException
import jakarta.mail.SendFailedException
import jakarta.mail.internet.InternetAddress
import java.net.ConnectException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CredentialMailFailoverTest {

    private val all = listOf("brevo", "mailjet")

    @Test
    fun `si el primero funciona no toca al segundo`() {
        val tried = mutableListOf<String>()
        val used = CredentialMailFailover.send("brevo", all) { tried.add(it) }
        assertEquals("brevo", used)
        assertEquals(listOf("brevo"), tried)
    }

    @Test
    fun `si el proveedor rechaza las credenciales pasa al otro`() {
        val tried = mutableListOf<String>()
        val used = CredentialMailFailover.send("brevo", all) {
            tried.add(it)
            if (it == "brevo") throw AuthenticationFailedException("525 5.7.1 Unauthorized IP address")
        }
        assertEquals("mailjet", used)
        assertEquals(listOf("brevo", "mailjet"), tried)
    }

    @Test
    fun `una caida de red tambien cuenta como fallo del proveedor`() {
        assertTrue(CredentialMailFailover.isProviderFailure(RuntimeException("envoltorio", ConnectException("timeout"))))
    }

    @Test
    fun `un correo de destinatario inexistente no se reintenta con otro proveedor`() {
        val tried = mutableListOf<String>()
        val invalid = SendFailedException("550 no existe", null, emptyArray(), emptyArray(), arrayOf(InternetAddress("x@y.com")))
        assertFailsWith<SendFailedException> {
            CredentialMailFailover.send("brevo", all) { tried.add(it); throw invalid }
        }
        assertEquals(listOf("brevo"), tried)
        assertFalse(CredentialMailFailover.isProviderFailure(invalid))
    }

    @Test
    fun `si todos los proveedores fallan se devuelve el primer error`() {
        val first = AuthenticationFailedException("clave mala de brevo")
        val error = assertFailsWith<AuthenticationFailedException> {
            CredentialMailFailover.send("brevo", all) {
                throw if (it == "brevo") first else AuthenticationFailedException("clave mala de mailjet")
            }
        }
        assertEquals(first, error)
    }
}
