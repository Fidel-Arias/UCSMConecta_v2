package org.ucsmconecta.data.repository

import org.ucsmconecta.data.model.login.OAuthTokenResponse
import org.ucsmconecta.data.network.ApiService
import org.ucsmconecta.core.security.TokenStorage

class AuthRepository(
    private val api: ApiService,
    private val tokenStorage: TokenStorage? = null
) {
    suspend fun exchangeCodeForToken(code: String, codeVerifier: String): Result<OAuthTokenResponse> {
        val result = api.exchangeCodeForTokens(code, codeVerifier)
        result.getOrNull()?.let { response ->
            tokenStorage?.saveTokens(
                accessToken = response.accessToken,
                refreshToken = response.refreshToken,
                role = "",
                id = 0L
            )
        }
        return result
    }
}