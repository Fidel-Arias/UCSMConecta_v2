package org.ucsmconecta.mod

import org.ucsmconecta.mod.core.security.OAuthState
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OAuthStateTest {

    @Test
    fun el_state_recibido_debe_ser_exactamente_el_enviado() {
        assertTrue(OAuthState.matches("abc123", "abc123"))
        assertFalse(OAuthState.matches("abc123", "abc124"))
        assertFalse(OAuthState.matches("abc123", "ABC123"))
    }

    @Test
    fun una_respuesta_sin_state_o_sin_haber_enviado_state_se_descarta() {
        assertFalse(OAuthState.matches("abc123", null))
        assertFalse(OAuthState.matches("abc123", ""))
        assertFalse(OAuthState.matches(null, "abc123"))
        assertFalse(OAuthState.matches(null, null))
        assertFalse(OAuthState.matches("", ""))
    }
}
