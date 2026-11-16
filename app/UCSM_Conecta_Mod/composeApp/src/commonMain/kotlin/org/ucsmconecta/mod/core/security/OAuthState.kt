package org.ucsmconecta.mod.core.security

/**
 * Parámetro `state` de OAuth2 (RFC 6749 §10.12): un valor aleatorio por intento de inicio de sesión. La respuesta del servidor
 * debe devolverlo igual; si no coincide, la respuesta no pertenece a este intento (CSRF / fijación del código) y se descarta.
 * Se suma a PKCE, que protege el canje del código, pero no ata la respuesta al intento que la originó.
 */
object OAuthState {

    /** 32 caracteres url-safe tomados de un valor aleatorio criptográfico (el mismo generador que el verificador PKCE). */
    fun generate(): String = PkceUtil.generatePkcePair().codeVerifier.take(32)

    /** Solo vale si se envió un state y el servidor devolvió exactamente el mismo. */
    fun matches(expected: String?, received: String?): Boolean =
        !expected.isNullOrEmpty() && expected == received
}
