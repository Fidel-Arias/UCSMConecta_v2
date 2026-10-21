package org.ucsmconecta.core.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.header
import io.ktor.http.Parameters
import io.ktor.http.encodedPath
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.ucsmconecta.core.BuildConfig
import org.ucsmconecta.core.security.TokenStorage
import org.ucsmconecta.data.model.login.OAuthTokenResponse

import io.ktor.client.plugins.websocket.WebSockets

/**
 * Fabrica el HttpClient de Ktor para la app multiplataforma UCSM_Conecta
 * configurado con Auth Bearer plugin y auto-refresco en 401 usando OAuth2.
 */
fun createHttpClient(
    tokenStorage: TokenStorage? = null
): HttpClient {
    return HttpClient {
        expectSuccess = false

        install(WebSockets)

        install(ContentNegotiation) {
            json(
                Json {
                    prettyPrint = true
                    isLenient = true
                    ignoreUnknownKeys = true
                }
            )
        }

        install(HttpTimeout) {
            connectTimeoutMillis = BuildConfig.CONNECT_TIMEOUT
            requestTimeoutMillis = BuildConfig.READ_TIMEOUT
            socketTimeoutMillis = BuildConfig.WRITE_TIMEOUT
        }

        if (tokenStorage != null) {
            install(Auth) {
                bearer {
                    loadTokens {
                        val accessToken = tokenStorage.getAccessToken() ?: return@loadTokens null
                        val refreshToken = tokenStorage.getRefreshToken()
                        BearerTokens(accessToken, refreshToken ?: "")
                    }
                    refreshTokens {
                        val refreshToken = tokenStorage.getRefreshToken()
                        if (refreshToken.isNullOrBlank()) {
                            tokenStorage.clear()
                            return@refreshTokens null
                        }

                        try {
                            val httpResponse: io.ktor.client.statement.HttpResponse = client.submitForm(
                                url = "${BuildConfig.BASE_URL}/oauth2/token",
                                formParameters = Parameters.build {
                                    append("grant_type", "refresh_token")
                                    append("client_id", "ucsmconecta-mobile")
                                    append("refresh_token", refreshToken)
                                }
                            )

                            if (!httpResponse.status.isSuccess()) {
                                tokenStorage.clear()
                                return@refreshTokens null
                            }

                            val response: OAuthTokenResponse = httpResponse.body()

                            tokenStorage.saveTokens(
                                accessToken = response.accessToken,
                                refreshToken = response.refreshToken ?: refreshToken,
                                role = tokenStorage.getRole() ?: "",
                                id = tokenStorage.getId()
                            )

                            BearerTokens(response.accessToken, response.refreshToken ?: refreshToken)
                        } catch (e: Exception) {
                            tokenStorage.clear()
                            null
                        }
                    }
                    sendWithoutRequest { request ->
                        !request.url.encodedPath.contains("/oauth2/authorize") &&
                        !request.url.encodedPath.contains("/oauth2/token")
                    }
                }
            }
        }

        install(DefaultRequest) {
            val base = BuildConfig.BASE_URL
            url(if (base.endsWith("/")) base else "$base/")
            header("Accept", "application/json")
        }
    }
}
