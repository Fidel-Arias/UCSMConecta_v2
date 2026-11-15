package org.ucsmconecta.mod.core.security

/** Forma de ingreso elegida en el login: "email" o "dni". */
data class SavedCredentials(
    val kind: String,
    val identifier: String,
    /** null cuando el usuario cerró sesión: se conserva el usuario pero no la contraseña. */
    val password: String?
)

/**
 * Datos de ingreso guardados en el teléfono (correo o DNI y contraseña) para precargar el login.
 * En Android viven en una base SQLite local cuyos valores se cifran con AES-256-GCM y una clave que no sale del Android Keystore.
 */
interface CredentialStore {
    suspend fun save(kind: String, identifier: String, password: String)
    suspend fun load(): SavedCredentials?

    /** Cierre de sesión: se conserva el usuario para precargarlo, pero se borra la contraseña. */
    suspend fun forgetPassword()

    /** Borra todo lo guardado. */
    suspend fun clear()
}

object CredentialRules {
    private const val MAX_IDENTIFIER = 254
    private const val MAX_PASSWORD = 256

    /** Valida lo que llega desde la página de login antes de guardarlo (null si no es válido). */
    fun sanitize(kind: String?, identifier: String?, password: String?): SavedCredentials? {
        val type = kind?.takeIf { it == "email" || it == "dni" } ?: return null
        val id = identifier?.trim()?.takeIf { it.isNotEmpty() && it.length <= MAX_IDENTIFIER } ?: return null
        val pw = password?.takeIf { it.isNotEmpty() && it.length <= MAX_PASSWORD } ?: return null
        return SavedCredentials(type, id, pw)
    }
}

expect fun getCredentialStore(): CredentialStore
