package org.ucsmconecta.mod

import org.ucsmconecta.mod.core.security.CredentialRules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CredentialRulesTest {

    @Test
    fun acepta_correo_y_dni_con_contrasena() {
        assertEquals("ana@ucsm.edu.pe", CredentialRules.sanitize("email", " ana@ucsm.edu.pe ", "Clave#123")?.identifier)
        assertEquals("dni", CredentialRules.sanitize("dni", "30000001", "Clave#123")?.kind)
    }

    @Test
    fun rechaza_tipo_desconocido_o_datos_vacios() {
        assertNull(CredentialRules.sanitize("otro", "ana@ucsm.edu.pe", "x"))
        assertNull(CredentialRules.sanitize(null, "ana@ucsm.edu.pe", "x"))
        assertNull(CredentialRules.sanitize("email", "  ", "x"))
        assertNull(CredentialRules.sanitize("email", "ana@ucsm.edu.pe", ""))
        assertNull(CredentialRules.sanitize("email", null, "x"))
    }

    @Test
    fun rechaza_valores_demasiado_largos() {
        assertNull(CredentialRules.sanitize("email", "a".repeat(255), "x"))
        assertNull(CredentialRules.sanitize("dni", "30000001", "p".repeat(257)))
    }

    @Test
    fun la_contrasena_no_se_recorta() {
        assertEquals(" con espacios ", CredentialRules.sanitize("dni", "30000001", " con espacios ")?.password)
    }
}
