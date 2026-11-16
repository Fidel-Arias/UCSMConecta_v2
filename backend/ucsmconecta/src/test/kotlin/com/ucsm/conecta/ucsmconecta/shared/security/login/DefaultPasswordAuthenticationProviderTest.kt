package com.ucsm.conecta.ucsmconecta.shared.security.login

import com.ucsm.conecta.ucsmconecta.shared.security.CustomUserDetails
import org.springframework.security.authentication.BadCredentialsException
import org.springframework.security.authentication.CredentialsExpiredException
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DefaultPasswordAuthenticationProviderTest {

    // BCrypt de coste mínimo: la prueba verifica la lógica, no la dureza del hash
    private val encoder = BCryptPasswordEncoder(4)

    private fun user(password: String) = CustomUserDetails(
        UUID.randomUUID(), UUID.randomUUID(), "ana@ucsm.edu.pe", "72345678", "Ana", "Lopez", null,
        "ana@ucsm.edu.pe", encoder.encode(password)!!, true, true, setOf()
    )

    private fun provider(user: CustomUserDetails) =
        DefaultPasswordAuthenticationProvider(UserDetailsService { user }, encoder)

    private fun attempt(provider: DefaultPasswordAuthenticationProvider, password: String) =
        provider.authenticate(UsernamePasswordAuthenticationToken.unauthenticated("ana@ucsm.edu.pe", password))

    @Test
    fun `la contrasena inicial (el DNI) no completa el ingreso y obliga a cambiarla`() {
        val ex = assertFailsWith<CredentialsExpiredException> { attempt(provider(user("72345678")), "72345678") }
        assertEquals(DefaultPassword.CHANGE_REQUIRED, ex.message)
    }

    @Test
    fun `una contrasena propia entra normalmente`() {
        val result = attempt(provider(user("Mi-clave-2026")), "Mi-clave-2026")
        assertTrue(result.isAuthenticated)
    }

    @Test
    fun `una contrasena incorrecta sigue siendo credenciales invalidas (y cuenta como intento)`() {
        assertFailsWith<BadCredentialsException> { attempt(provider(user("Mi-clave-2026")), "otra") }
        // aunque la cuenta aun tenga el DNI, una clave equivocada no revela que sea la inicial
        assertFailsWith<BadCredentialsException> { attempt(provider(user("72345678")), "equivocada") }
    }

    @Test
    fun `el DNI vacio nunca se considera contrasena inicial`() {
        assertEquals(false, DefaultPassword.isDefault("", ""))
    }
}
