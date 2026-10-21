package org.ucsmconecta.mod.data.repository

import org.ucsmconecta.mod.core.security.TokenStorage
import org.ucsmconecta.mod.data.model.login.OAuthTokenResponse
import org.ucsmconecta.mod.data.network.ApiService

class AuthRepository(
    private val api: ApiService,
    private val tokenStorage: TokenStorage? = null
) {
    suspend fun exchangeCodeForToken(code: String, codeVerifier: String): Result<OAuthTokenResponse> {
        val result = api.exchangeCodeForTokens(code, codeVerifier)
        result.getOrNull()?.let { response ->
            tokenStorage?.saveTokens(
                accessToken = response.accessToken,
                refreshToken = response.refreshToken ?: "",
                role = "COLABORADOR",
                id = 0L
            )
        }
        return result
    }
}