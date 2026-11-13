package com.ucsm.conecta.ucsmconecta.shared.security.login

import com.ucsm.conecta.ucsmconecta.audit.application.AuditLogService
import com.ucsm.conecta.ucsmconecta.identity.person.infraestructure.persistence.PersonJpaEntity
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaEntity
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PasswordChangeServiceTest {

    private val encoder = BCryptPasswordEncoder(4)
    private val users = mock(UserAccountJpaRepository::class.java)
    private val attempts = mock(LoginAttemptService::class.java)
    private val audit = mock(AuditLogService::class.java)
    private val service = PasswordChangeService(users, encoder, attempts, audit)

    private fun givenUser(password: String = "12345678", active: Boolean = true, lockedUntil: Instant? = null): UserAccountJpaEntity {
        val person = mock(PersonJpaEntity::class.java)
        `when`(person.documentNumber).thenReturn("12345678")
        `when`(person.email).thenReturn("ana@ucsm.edu.pe")
        `when`(person.isActive).thenReturn(true)
        val user = mock(UserAccountJpaEntity::class.java)
        `when`(user.id).thenReturn(5L)
        `when`(user.person).thenReturn(person)
        `when`(user.isActive).thenReturn(active)
        `when`(user.passwordHash).thenReturn(encoder.encode(password))
        `when`(user.lockedUntil).thenReturn(lockedUntil)
        `when`(users.findByIdentifier("ana@ucsm.edu.pe")).thenReturn(user)
        return user
    }

    @Test
    fun `con datos validos guarda la nueva contrasena, reinicia el bloqueo y deja auditoria`() {
        val user = givenUser()
        assertEquals(PasswordChangeService.Result.Changed, service.change("ana@ucsm.edu.pe", "12345678", "Segura#2026", "Segura#2026", "el portal web"))
        org.mockito.ArgumentCaptor.forClass(String::class.java).let { c ->
            verify(user).passwordHash = c.capture() ?: ""
            assertTrue(encoder.matches("Segura#2026", c.value))
        }
        verify(user).failedLoginAttempts = 0
        verify(users).save(user)
        verify(audit).logEvent(
            action = "PASSWORD_CHANGED_BY_USER", entityType = "UserAccount", entityId = 5L,
            newValues = "{\"motivo\": \"Cambio de contraseña desde el portal web\"}", userId = 5L
        )
    }

    @Test
    fun `una contrasena actual mala da el error generico y cuenta el intento`() {
        givenUser()
        `when`(attempts.recordFailure("ana@ucsm.edu.pe")).thenReturn(false)
        assertEquals(PasswordChangeService.Result.InvalidCredentials, service.change("ana@ucsm.edu.pe", "mala", "Segura#2026", "Segura#2026", "x"))
        verify(attempts).recordFailure("ana@ucsm.edu.pe")
    }

    @Test
    fun `el quinto fallo devuelve bloqueada`() {
        givenUser()
        `when`(attempts.recordFailure("ana@ucsm.edu.pe")).thenReturn(true)
        assertEquals(PasswordChangeService.Result.Locked, service.change("ana@ucsm.edu.pe", "mala", "Segura#2026", "Segura#2026", "x"))
    }

    @Test
    fun `una cuenta bloqueada se rechaza aunque la contrasena sea correcta y sin sumar intentos`() {
        givenUser(lockedUntil = Instant.now().plusSeconds(30))
        assertEquals(PasswordChangeService.Result.Locked, service.change("ana@ucsm.edu.pe", "12345678", "Segura#2026", "Segura#2026", "x"))
        verifyNoInteractions(attempts)
    }

    @Test
    fun `usuario inexistente o desactivado da el mismo error generico sin contar intentos`() {
        assertEquals(PasswordChangeService.Result.InvalidCredentials, service.change("noexiste@x.com", "x", "Segura#2026", "Segura#2026", "x"))
        givenUser(active = false)
        assertEquals(PasswordChangeService.Result.InvalidCredentials, service.change("ana@ucsm.edu.pe", "12345678", "Segura#2026", "Segura#2026", "x"))
        verifyNoInteractions(attempts)
    }

    @Test
    fun `las reglas de la contrasena nueva se aplican`() {
        givenUser()
        fun errors(nueva: String, confirma: String = nueva): List<String> =
            (service.change("ana@ucsm.edu.pe", "12345678", nueva, confirma, "x") as PasswordChangeService.Result.PolicyViolation).errors
        assertTrue(errors("abc").any { "al menos 8" in it })
        assertTrue(errors("12345678").any { "DNI" in it })
        assertTrue(errors("ANA@ucsm.edu.pe").any { "correo" in it })
        assertTrue(errors("Segura#2026", "Otra#2026").any { "no coinciden" in it })
    }

    @Test
    fun `la nueva debe ser distinta de la actual`() {
        givenUser(password = "Actual#2026")
        val r = service.change("ana@ucsm.edu.pe", "Actual#2026", "Actual#2026", "Actual#2026", "x") as PasswordChangeService.Result.PolicyViolation
        assertTrue(r.errors.any { "distinta de la actual" in it })
    }
}
