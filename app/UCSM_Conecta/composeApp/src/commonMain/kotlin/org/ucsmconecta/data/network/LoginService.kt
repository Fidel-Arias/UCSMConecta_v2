package org.ucsmconecta.data.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.ucsmconecta.data.errors.ErrorResponse
import org.ucsmconecta.data.model.login.LoginRequest
import org.ucsmconecta.data.model.login.LoginResponse

import org.ucsmconecta.data.network.ApiConfig

class LoginService(
    private val client: HttpClient
) {
    private val BASE_URL = ApiConfig.BASE_URL
    suspend fun fetchLoginPost(request: LoginRequest): Result<LoginResponse> {
        return try {
            val responseText = client.post("$BASE_URL/api/auth/login") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }.bodyAsText()

            println("🔥 Respuesta del servidor: $responseText")

            // Intentar parsear como LoginResponse
            val login = Json.decodeFromString<LoginResponse>(responseText)
            Result.success(login)
        } catch (e: SerializationException) {
            // Si falla, intentar parsear como ErrorResponse
            try {
                val error = Json.decodeFromString<ErrorResponse>(e.message ?: "")
                Result.failure(Exception(error.error))
            } catch (_: Exception) {
                Result.failure(Exception("Error desconocido al procesar la respuesta"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}