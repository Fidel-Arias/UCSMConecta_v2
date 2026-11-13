package com.ucsm.conecta.ucsmconecta.shared.security.login

import com.ucsm.conecta.ucsmconecta.shared.security.CustomUserDetails
import org.springframework.security.authentication.BadCredentialsException
import org.springframework.security.authentication.LockedException
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.core.userdetails.UserDetailsService
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DniPasswordAwareAuthenticationProviderTest {

    private val encoder = BCryptPasswordEncoder(4)
    private val userCode = UUID.randomUUID()

    private fun provider(storedPassword: String, locked: Boolean = false): DniPasswordAwareAuthenticationProvider {
        val user = CustomUserDetails(
            userCode = userCode, personCode = UUID.randomUUID(), email = "ana@ucsm.edu.pe", documentNumber = "12345678",
            names = "Ana", paternalSurname = "Lopez", maternalSurname = null, identifier = "ana@ucsm.edu.pe",
            passwordHash = encoder.encode(storedPassword)!!, enabled = true, accountNonLocked = !locked, roles = emptySet()
        )
        val service = UserDetailsService { user }
        return DniPasswordAwareAuthenticationProvider(service).also { it.setPasswordEncoder(encoder) }
    }

    private fun login(provider: DniPasswordAwareAuthenticationProvider, password: String) =
        provider.authenticate(UsernamePasswordAuthenticationToken.unauthenticated("ana@ucsm.edu.pe", password))

    @Test
    fun `si la contrasena correcta es el DNI se exige cambiarla y no se autentica`() {
        val e = assertFailsWith<PasswordChangeRequiredException> { login(provider("12345678"), "12345678") }
        assertEquals(userCode, e.userCode)
    }

    @Test
    fun `una contrasena propia correcta inicia sesion normalmente`() {
        val auth = login(provider("Segura#2026"), "Segura#2026")
        assertTrue(auth.isAuthenticated)
    }

    @Test
    fun `una contrasena incorrecta sigue siendo credenciales invalidas, aunque sea el DNI`() {
        assertFailsWith<BadCredentialsException> { login(provider("Segura#2026"), "12345678") }
        assertFailsWith<BadCredentialsException> { login(provider("Segura#2026"), "otra") }
    }

    @Test
    fun `una cuenta bloqueada se rechaza antes de mirar la contrasena`() {
        assertFailsWith<LockedException> { login(provider("Segura#2026", locked = true), "Segura#2026") }
        assertFailsWith<LockedException> { login(provider("12345678", locked = true), "12345678") }
    }
}
