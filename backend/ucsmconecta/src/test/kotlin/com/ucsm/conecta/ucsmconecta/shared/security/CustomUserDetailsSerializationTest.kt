package com.ucsm.conecta.ucsmconecta.shared.security

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.context.SecurityContext
import org.springframework.security.core.context.SecurityContextImpl
import org.springframework.security.core.userdetails.UserDetails
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Tomcat guarda la sesión (con el usuario autenticado) en disco al reiniciar: debe poder serializarse y no incluir el hash. */
class CustomUserDetailsSerializationTest {

    private val user = CustomUserDetails(
        userCode = UUID.randomUUID(), personCode = UUID.randomUUID(), email = "ana@ucsm.edu.pe", documentNumber = "12345678",
        names = "Ana", paternalSurname = "Lopez", maternalSurname = null, identifier = "ana@ucsm.edu.pe",
        passwordHash = "HASH-SECRETO-DE-PRUEBA", enabled = true, accountNonLocked = true, roles = setOf("ADMIN")
    )

    private fun roundTrip(context: SecurityContext): Pair<ByteArray, SecurityContext> {
        val bytes = ByteArrayOutputStream().also { ObjectOutputStream(it).use { out -> out.writeObject(context) } }.toByteArray()
        return bytes to ObjectInputStream(ByteArrayInputStream(bytes)).use { it.readObject() as SecurityContext }
    }

    @Test
    fun `el contexto de seguridad se guarda y se lee con el mismo usuario y roles`() {
        val context = SecurityContextImpl(UsernamePasswordAuthenticationToken.authenticated(user, null, user.authorities))
        val (_, restored) = roundTrip(context)

        val principal = restored.authentication!!.principal as CustomUserDetails
        assertEquals(user.userCode, principal.userCode)
        assertEquals(user.documentNumber, principal.documentNumber)
        assertEquals(user.username, principal.username)
        assertEquals(user.authorities.map { it.authority }.toSet(), restored.authentication!!.authorities.map { it.authority }.toSet())
        assertTrue(restored.authentication!!.isAuthenticated)
    }

    @Test
    fun `el hash de la contrasena no se escribe en disco`() {
        val context = SecurityContextImpl(UsernamePasswordAuthenticationToken.authenticated(user, null, user.authorities))
        val (bytes, restored) = roundTrip(context)

        assertFalse(String(bytes, Charsets.ISO_8859_1).contains("HASH-SECRETO-DE-PRUEBA"))
        assertNull((restored.authentication!!.principal as UserDetails).password)
    }
}
