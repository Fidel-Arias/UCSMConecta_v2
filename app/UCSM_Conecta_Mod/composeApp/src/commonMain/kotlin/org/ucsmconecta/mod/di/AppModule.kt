package org.ucsmconecta.mod.di

import io.ktor.client.HttpClient
import org.ucsmconecta.mod.core.network.createHttpClient
import org.ucsmconecta.mod.core.security.TokenStorage
import org.ucsmconecta.mod.data.network.ApiService
import org.ucsmconecta.mod.data.repository.AuthRepository
import org.ucsmconecta.mod.data.repository.ColaboradorRepository

/**
 * Contenedor de Inyección de Dependencias para UCSM_Conecta_Mod.
 */
class AppModule(
    val tokenStorage: TokenStorage
) {
    val httpClient: HttpClient by lazy {
        createHttpClient(tokenStorage)
    }

    val apiService: ApiService by lazy {
        ApiService(httpClient, tokenStorage)
    }

    val authRepository: AuthRepository by lazy {
        AuthRepository(apiService)
    }

    val colaboradorRepository: ColaboradorRepository by lazy {
        ColaboradorRepository(apiService)
    }
}
