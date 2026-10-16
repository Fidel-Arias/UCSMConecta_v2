package org.ucsmconecta.mod.core.security

/**
 * Interfaz de almacenamiento seguro para tokens OAuth 2.0 y credenciales de sesión en UCSM_Conecta_Mod.
 */
interface TokenStorage {
    suspend fun saveTokens(accessToken: String, refreshToken: String?, role: String = "", id: Long = 0L)
    suspend fun getAccessToken(): String?
    suspend fun getRefreshToken(): String?
    suspend fun getRole(): String?
    suspend fun getId(): Long
    suspend fun clear()

    suspend fun saveToken(token: String, role: String, id: Long) {
        saveTokens(token, null, role, id)
    }
    suspend fun getToken(): String? = getAccessToken()
}

expect fun getTokenStorage(): TokenStorage
