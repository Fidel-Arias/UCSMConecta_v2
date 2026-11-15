package org.ucsmconecta.mod.core.security

/**
 * iOS no guarda datos de ingreso: esa plataforma usa el portal web, y guardarlos exigiría el Keychain.
 * shortcut: sin persistencia, el usuario escribe sus datos cada vez; implementar con Keychain si se publica la app iOS.
 */
private object NoCredentialStore : CredentialStore {
    override suspend fun save(kind: String, identifier: String, password: String) = Unit
    override suspend fun load(): SavedCredentials? = null
    override suspend fun forgetPassword() = Unit
    override suspend fun clear() = Unit
}

actual fun getCredentialStore(): CredentialStore = NoCredentialStore
