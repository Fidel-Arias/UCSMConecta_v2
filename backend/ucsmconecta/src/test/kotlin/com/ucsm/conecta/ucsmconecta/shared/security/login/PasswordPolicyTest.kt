package com.ucsm.conecta.ucsmconecta.shared.security.login

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PasswordPolicyTest {

    private fun errors(new: String, confirm: String = new, dni: String = "12345678", email: String? = "ana@ucsm.edu.pe") =
        PasswordPolicy.validate(new, confirm, dni, email)

    @Test
    fun `una contrasena valida no da errores`() {
        assertEquals(emptyList(), errors("Segura#2026"))
        assertEquals(emptyList(), errors("ocho-ocho"))
    }

    @Test
    fun `menos de 8 caracteres se rechaza`() {
        assertTrue(errors("Abc#123").any { "al menos 8" in it })
        assertEquals(emptyList(), errors("Abc#1234"))
    }

    @Test
    fun `no puede ser el DNI`() {
        assertTrue(errors("12345678").any { "DNI" in it })
        assertTrue(errors(" 12345678 ").any { "DNI" in it })
    }

    @Test
    fun `no puede ser el correo, sin importar mayusculas`() {
        assertTrue(errors("ana@ucsm.edu.pe").any { "correo" in it })
        assertTrue(errors("ANA@UCSM.EDU.PE").any { "correo" in it })
    }

    @Test
    fun `la confirmacion debe coincidir`() {
        assertTrue(errors("Segura#2026", "Segura#2027").any { "no coinciden" in it })
    }

    @Test
    fun `vacia o solo espacios se rechaza y una demasiado larga tambien`() {
        assertTrue(errors("").isNotEmpty())
        assertTrue(errors("        ").isNotEmpty())
        assertTrue(errors("a".repeat(73)).any { "demasiado larga" in it })
        assertEquals(emptyList(), errors("a".repeat(72)))
    }

    @Test
    fun `sin correo registrado solo aplican las demas reglas`() {
        assertEquals(emptyList(), errors("Segura#2026", email = null))
    }
}
