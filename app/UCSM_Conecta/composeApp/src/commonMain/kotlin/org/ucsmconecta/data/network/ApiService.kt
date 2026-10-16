package org.ucsmconecta.data.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.headers
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import okio.IOException
import org.ucsmconecta.data.errors.ErrorResponse
import org.ucsmconecta.data.model.login.LoginRequest
import org.ucsmconecta.data.model.login.LoginResponse
import org.ucsmconecta.data.model.me.CancelRegistrationRequestDto
import org.ucsmconecta.data.model.me.CreateMyCommentRequestDto
import org.ucsmconecta.data.model.me.CreateRegistrationRequestDto
import org.ucsmconecta.data.model.me.CreateVoteRequestDto
import org.ucsmconecta.data.model.me.MeCommentDto
import org.ucsmconecta.data.model.me.MeCongressDto
import org.ucsmconecta.data.model.me.MeProfileDto
import org.ucsmconecta.data.model.me.MeScheduleDto
import org.ucsmconecta.data.model.me.MyAttendanceDto
import org.ucsmconecta.data.model.me.MyRefreshmentDto
import org.ucsmconecta.data.model.me.PresentationRegistrationDto
import org.ucsmconecta.data.model.me.UpdateMyCommentRequestDto
import org.ucsmconecta.data.model.me.UpdateVoteRequestDto
import org.ucsmconecta.data.model.me.VoteDto
import org.ucsmconecta.core.errors.ConnectionError
import org.ucsmconecta.core.errors.EntityNotFound
import org.ucsmconecta.core.errors.UnauthorizedException
import io.ktor.client.request.forms.submitForm
import io.ktor.http.Parameters
import org.ucsmconecta.data.model.login.OAuthTokenResponse
import org.ucsmconecta.core.security.TokenStorage


class ApiService(
    private val client: HttpClient,
    private val tokenStorage: TokenStorage?
) {
    val baseUrl: String = ApiConfig.BASE_URL

    private val json = Json { ignoreUnknownKeys = true }

    private suspend fun llamarToken() = tokenStorage?.getAccessToken() ?: throw IllegalStateException("Token no encontrado")

    /**
     * OAuth2 Token Exchange via PKCE (/oauth2/token)
     */
    suspend fun exchangeCodeForTokens(
        code: String,
        codeVerifier: String,
        redirectUri: String = "ucsmconecta://oauth/callback",
        clientId: String = "ucsmconecta-mobile"
    ): Result<OAuthTokenResponse> {
        return try {
            val response: HttpResponse = client.submitForm(
                url = "$baseUrl/oauth2/token",
                formParameters = Parameters.build {
                    append("grant_type", "authorization_code")
                    append("client_id", clientId)
                    append("redirect_uri", redirectUri)
                    append("code", code)
                    append("code_verifier", codeVerifier)
                }
            )

            val bodyText = response.bodyAsText()
            if (response.status.isSuccess()) {
                val tokenResponse = json.decodeFromString<OAuthTokenResponse>(bodyText)
                Result.success(tokenResponse)
            } else {
                Result.failure(Exception("Error en OAuth2 Token Exchange: ${response.status} - $bodyText"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Refrescar Access Token via Refresh Token (/oauth2/token)
     */
    suspend fun refreshOAuthToken(
        refreshToken: String,
        clientId: String = "ucsmconecta-mobile"
    ): Result<OAuthTokenResponse> {
        return try {
            val response: HttpResponse = client.submitForm(
                url = "$baseUrl/oauth2/token",
                formParameters = Parameters.build {
                    append("grant_type", "refresh_token")
                    append("client_id", clientId)
                    append("refresh_token", refreshToken)
                }
            )

            val bodyText = response.bodyAsText()
            if (response.status.isSuccess()) {
                val tokenResponse = json.decodeFromString<OAuthTokenResponse>(bodyText)
                Result.success(tokenResponse)
            } else {
                Result.failure(Exception("Error al refrescar token OAuth2: ${response.status}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Autenticación OAuth2 / Login
     */
    suspend fun login(request: LoginRequest): Result<LoginResponse> {
        return try {
            val response: HttpResponse = client.post("$baseUrl/api/auth/login") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }

            val bodyText = response.bodyAsText()

            if (response.status.isSuccess()) {
                val loginResponse = json.decodeFromString<LoginResponse>(bodyText)
                Result.success(loginResponse)
            } else {
                val errorResponse = try {
                    json.decodeFromString<ErrorResponse>(bodyText)
                } catch (_: Exception) {
                    ErrorResponse(error = "Error de autenticación: ${response.status}")
                }
                Result.failure(Exception(errorResponse.message ?: errorResponse.error ?: "Error de autenticación"))
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(ConnectionError("Tiempo de espera agotado"))
        } catch (e: IOException) {
            Result.failure(ConnectionError("Error de conexión con el servidor"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun parseErrorMessage(response: HttpResponse, defaultMsg: String): String {
        return try {
            val bodyText = response.bodyAsText()
            val err = json.decodeFromString<ErrorResponse>(bodyText)
            err.message ?: err.error ?: defaultMsg
        } catch (_: Exception) {
            defaultMsg
        }
    }

    /**
     * Obteners Perfil del Estudiante Autenticado (/api/v2/me)
     */
    suspend fun obtenerPerfilMe(): Result<MeProfileDto> {
        return try {
            llamarToken()
            val response = client.get("$baseUrl/api/v2/me") {
                contentType(ContentType.Application.Json)
            }

            when (response.status) {
                HttpStatusCode.OK -> Result.success(response.body())
                HttpStatusCode.Unauthorized -> {
                    Result.failure(UnauthorizedException("Sesión expirada o no autorizada"))
                }
                HttpStatusCode.Forbidden -> {
                    val msg = parseErrorMessage(response, "Acceso denegado")
                    Result.failure(UnauthorizedException(msg))
                }
                HttpStatusCode.NotFound -> {
                    val msg = parseErrorMessage(response, "Perfil de participante no encontrado")
                    Result.failure(EntityNotFound(msg))
                }
                else -> {
                    val msg = parseErrorMessage(response, "Error inesperado en el servidor")
                    Result.failure(Exception(msg))
                }
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(ConnectionError("Tiempo de espera agotado"))
        } catch (e: IOException) {
            Result.failure(ConnectionError("Error de conexión"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Obtener Congresos del Estudiante Autenticado (/api/v2/me/congresses)
     */
    suspend fun obtenerMisCongresos(): Result<List<MeCongressDto>> {
        return try {
            llamarToken()
            val response = client.get("$baseUrl/api/v2/me/congresses") {
                contentType(ContentType.Application.Json)
            }

            when (response.status) {
                HttpStatusCode.OK -> Result.success(response.body())
                HttpStatusCode.Unauthorized -> {
                    Result.failure(UnauthorizedException("Sesión expirada o no autorizada"))
                }
                HttpStatusCode.Forbidden -> {
                    val msg = parseErrorMessage(response, "Acceso denegado")
                    Result.failure(UnauthorizedException(msg))
                }
                else -> {
                    val msg = parseErrorMessage(response, "Error inesperado en el servidor")
                    Result.failure(Exception(msg))
                }
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(ConnectionError("Tiempo de espera agotado"))
        } catch (e: IOException) {
            Result.failure(ConnectionError("Error de conexión"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Obtener Cronograma de Ponencias (/api/v2/me/congresses/{congressCode}/schedule)
     */
    suspend fun obtenerCronogramaMe(congressCode: String): Result<MeScheduleDto> {
        return try {
            llamarToken()
            val response = client.get("$baseUrl/api/v2/me/congresses/$congressCode/schedule") {
                contentType(ContentType.Application.Json)
            }

            when (response.status) {
                HttpStatusCode.OK -> Result.success(response.body())
                HttpStatusCode.Unauthorized -> {
                    Result.failure(UnauthorizedException("Sesión expirada o no autorizada"))
                }
                HttpStatusCode.Forbidden -> {
                    val msg = parseErrorMessage(response, "Acceso denegado")
                    Result.failure(UnauthorizedException(msg))
                }
                HttpStatusCode.NotFound -> {
                    val msg = parseErrorMessage(response, "No estás inscrito en este congreso")
                    Result.failure(EntityNotFound(msg))
                }
                else -> {
                    val msg = parseErrorMessage(response, "Error al obtener cronograma: ${response.status}")
                    Result.failure(Exception(msg))
                }
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(ConnectionError("Tiempo de espera agotado"))
        } catch (e: IOException) {
            Result.failure(ConnectionError("Error de conexión"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Obtener Asistencias Registradas (/api/v2/me/congresses/{congressCode}/attendances)
     */
    suspend fun obtenerMisAsistencias(congressCode: String): Result<List<MyAttendanceDto>> {
        return try {
            llamarToken()
            val response = client.get("$baseUrl/api/v2/me/congresses/$congressCode/attendances") {
                contentType(ContentType.Application.Json)
            }

            when (response.status) {
                HttpStatusCode.OK -> Result.success(response.body())
                HttpStatusCode.Unauthorized -> {
                    Result.failure(UnauthorizedException("Sesión expirada o no autorizada"))
                }
                HttpStatusCode.Forbidden -> {
                    val msg = parseErrorMessage(response, "Acceso denegado")
                    Result.failure(UnauthorizedException(msg))
                }
                else -> {
                    val msg = parseErrorMessage(response, "Error al obtener asistencias: ${response.status}")
                    Result.failure(Exception(msg))
                }
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(ConnectionError("Tiempo de espera agotado"))
        } catch (e: IOException) {
            Result.failure(ConnectionError("Error de conexión"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Obtener Estado de Refrigerios (/api/v2/me/congresses/{congressCode}/refreshments)
     */
    suspend fun obtenerMisRefrigerios(congressCode: String): Result<List<MyRefreshmentDto>> {
        return try {
            llamarToken()
            val response = client.get("$baseUrl/api/v2/me/congresses/$congressCode/refreshments") {
                contentType(ContentType.Application.Json)
            }

            when (response.status) {
                HttpStatusCode.OK -> Result.success(response.body())
                HttpStatusCode.Unauthorized -> {
                    Result.failure(UnauthorizedException("Sesión expirada o no autorizada"))
                }
                HttpStatusCode.Forbidden -> {
                    val msg = parseErrorMessage(response, "Acceso denegado")
                    Result.failure(UnauthorizedException(msg))
                }
                else -> {
                    val msg = parseErrorMessage(response, "Error al obtener refrigerios: ${response.status}")
                    Result.failure(Exception(msg))
                }
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(ConnectionError("Tiempo de espera agotado"))
        } catch (e: IOException) {
            Result.failure(ConnectionError("Error de conexión"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Obtener Votos Emitidos por el Participante (/api/v2/me/congresses/{congressCode}/votes)
     */
    suspend fun obtenerMisVotos(congressCode: String): Result<List<org.ucsmconecta.data.model.me.MyVoteResponseDto>> {
        return try {
            llamarToken()
            val response = client.get("$baseUrl/api/v2/me/congresses/$congressCode/votes") {
                contentType(ContentType.Application.Json)
            }

            when (response.status) {
                HttpStatusCode.OK -> Result.success(response.body())
                HttpStatusCode.Unauthorized -> {
                    Result.failure(UnauthorizedException("Sesión expirada o no autorizada"))
                }
                HttpStatusCode.Forbidden -> {
                    val msg = parseErrorMessage(response, "Acceso denegado")
                    Result.failure(UnauthorizedException(msg))
                }
                else -> {
                    val msg = parseErrorMessage(response, "Error al obtener votos: ${response.status}")
                    Result.failure(Exception(msg))
                }
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(ConnectionError("Tiempo de espera agotado"))
        } catch (e: IOException) {
            Result.failure(ConnectionError("Error de conexión"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Comentarios del Congreso: Listar (/api/v2/me/congresses/{congressCode}/comments)
     */
    suspend fun obtenerComentariosMe(congressCode: String): Result<List<MeCommentDto>> {
        return try {
            llamarToken()
            val response = client.get("$baseUrl/api/v2/me/congresses/$congressCode/comments") {
                contentType(ContentType.Application.Json)
            }

            when (response.status) {
                HttpStatusCode.OK -> {
                    val bodyText = response.bodyAsText()
                    // Si el backend devuelve PageResponse, extraemos 'content'
                    val comments = try {
                        val pageObj = json.parseToJsonElement(bodyText)
                        val contentElement = pageObj.let { 
                            if (it is kotlinx.serialization.json.JsonObject && it.containsKey("content")) {
                                it["content"]
                            } else null 
                        }
                        if (contentElement != null) {
                            json.decodeFromJsonElement(kotlinx.serialization.builtins.ListSerializer(MeCommentDto.serializer()), contentElement)
                        } else {
                            json.decodeFromString<List<MeCommentDto>>(bodyText)
                        }
                    } catch (_: Exception) {
                        json.decodeFromString<List<MeCommentDto>>(bodyText)
                    }
                    Result.success(comments)
                }
                HttpStatusCode.Unauthorized -> {
                    Result.failure(UnauthorizedException("Sesión expirada o no autorizada"))
                }
                HttpStatusCode.Forbidden -> {
                    val msg = parseErrorMessage(response, "Acceso denegado")
                    Result.failure(UnauthorizedException(msg))
                }
                else -> {
                    val msg = parseErrorMessage(response, "Error al cargar comentarios: ${response.status}")
                    Result.failure(Exception(msg))
                }
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(ConnectionError("Tiempo de espera agotado"))
        } catch (e: IOException) {
            Result.failure(ConnectionError("Error de conexión"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Comentarios del Congreso: Crear (/api/v2/me/congresses/{congressCode}/comments)
     */
    suspend fun publicarComentarioMe(congressCode: String, content: String, parentCommentCode: String? = null): Result<MeCommentDto> {
        return try {
            llamarToken()
            val request = CreateMyCommentRequestDto(content = content, parentCommentCode = parentCommentCode)
            val response = client.post("$baseUrl/api/v2/me/congresses/$congressCode/comments") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }

            when (response.status) {
                HttpStatusCode.Created, HttpStatusCode.OK -> Result.success(response.body())
                HttpStatusCode.Unauthorized -> {
                    Result.failure(UnauthorizedException("Sesión expirada o no autorizada"))
                }
                HttpStatusCode.Forbidden -> {
                    val msg = parseErrorMessage(response, "Acceso denegado")
                    Result.failure(UnauthorizedException(msg))
                }
                else -> {
                    val msg = parseErrorMessage(response, "Error al publicar comentario: ${response.status}")
                    Result.failure(Exception(msg))
                }
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(ConnectionError("Tiempo de espera agotado"))
        } catch (e: IOException) {
            Result.failure(ConnectionError("Error de conexión"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Comentarios del Congreso: Eliminar/Soft-delete (/api/v2/me/congresses/{congressCode}/comments/{commentCode})
     */
    suspend fun eliminarComentarioMe(congressCode: String, commentCode: String): Result<Unit> {
        return try {
            llamarToken()
            val response = client.delete("$baseUrl/api/v2/me/congresses/$congressCode/comments/$commentCode")

            when (response.status) {
                HttpStatusCode.NoContent, HttpStatusCode.OK -> Result.success(Unit)
                else -> {
                    val msg = parseErrorMessage(response, "Error al eliminar comentario: ${response.status}")
                    Result.failure(Exception(msg))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Revocar Token en el servidor de autorización OAuth2 (/oauth2/revoke)
     */
    suspend fun revokeOAuthToken(
        tokenToRevoke: String,
        tokenTypeHint: String = "refresh_token",
        clientId: String = "ucsmconecta-mobile"
    ): Result<Unit> {
        return try {
            val response: HttpResponse = client.submitForm(
                url = "$baseUrl/oauth2/revoke",
                formParameters = Parameters.build {
                    append("client_id", clientId)
                    append("token", tokenToRevoke)
                    append("token_type_hint", tokenTypeHint)
                }
            )
            if (response.status.isSuccess()) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Error al revocar token: ${response.status}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Inscripción a Presentaciones
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Inscribirse a una sesión de ponencia
     * POST /api/v2/me/congresses/{congressCode}/registrations
     */
    suspend fun inscribirseAPresentacion(
        congressCode: String,
        participantCongressCode: String,
        sessionCode: String
    ): Result<PresentationRegistrationDto> {
        return try {
            llamarToken()
            val request = CreateRegistrationRequestDto(presentationSessionCode = sessionCode)
            val response = client.post(
                "$baseUrl/api/v2/me/congresses/$congressCode/registrations"
            ) {
                contentType(ContentType.Application.Json)
                setBody(request)
            }

            when (response.status) {
                HttpStatusCode.Created, HttpStatusCode.OK -> Result.success(response.body())
                HttpStatusCode.Unauthorized -> Result.failure(UnauthorizedException("Sesión expirada"))
                HttpStatusCode.Forbidden -> {
                    val msg = parseErrorMessage(response, "Acceso denegado")
                    Result.failure(Exception(msg))
                }
                HttpStatusCode.Conflict -> {
                    val msg = parseErrorMessage(response, "Ya estás inscrito en una presentación de este bloque")
                    Result.failure(Exception(msg))
                }
                else -> {
                    val msg = parseErrorMessage(response, "Error al inscribirse: ${response.status}")
                    Result.failure(Exception(msg))
                }
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(ConnectionError("Tiempo de espera agotado"))
        } catch (e: IOException) {
            Result.failure(ConnectionError("Error de conexión"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Cancelar inscripción a una presentación
     * POST /api/v2/me/congresses/{congressCode}/registrations/{registrationCode}/cancel
     */
    suspend fun cancelarInscripcion(
        congressCode: String,
        participantCongressCode: String,
        registrationCode: String,
        reason: String? = null
    ): Result<PresentationRegistrationDto> {
        return try {
            llamarToken()
            val request = CancelRegistrationRequestDto(reason = reason)
            val response = client.post(
                "$baseUrl/api/v2/me/congresses/$congressCode/registrations/$registrationCode/cancel"
            ) {
                contentType(ContentType.Application.Json)
                setBody(request)
            }

            when (response.status) {
                HttpStatusCode.OK -> Result.success(response.body())
                HttpStatusCode.Unauthorized -> Result.failure(UnauthorizedException("Sesión expirada"))
                HttpStatusCode.Forbidden -> {
                    val msg = parseErrorMessage(response, "Acceso denegado")
                    Result.failure(Exception(msg))
                }
                HttpStatusCode.Conflict -> {
                    val msg = parseErrorMessage(response, "La inscripción ya fue cancelada")
                    Result.failure(Exception(msg))
                }
                else -> {
                    val msg = parseErrorMessage(response, "Error al cancelar inscripción: ${response.status}")
                    Result.failure(Exception(msg))
                }
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(ConnectionError("Tiempo de espera agotado"))
        } catch (e: IOException) {
            Result.failure(ConnectionError("Error de conexión"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Votación por Estrellas
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Crear voto para una presentación (requiere asistencia registrada)
     * POST /api/v2/me/congresses/{congressCode}/votes
     */
    suspend fun crearVoto(
        congressCode: String,
        attendanceCode: String,
        score: Int
    ): Result<VoteDto> {
        return try {
            llamarToken()
            val request = CreateVoteRequestDto(attendanceCode = attendanceCode, score = score)
            val response = client.post("$baseUrl/api/v2/me/congresses/$congressCode/votes") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }

            when (response.status) {
                HttpStatusCode.Created, HttpStatusCode.OK -> {
                    val bodyText = response.bodyAsText()
                    val voteJson = json.parseToJsonElement(bodyText)
                    val obj = voteJson as? kotlinx.serialization.json.JsonObject
                    val code = obj?.get("code")?.let {
                        (it as? kotlinx.serialization.json.JsonPrimitive)?.content
                    } ?: ""
                    val scoreVal = obj?.get("score")?.let {
                        (it as? kotlinx.serialization.json.JsonPrimitive)?.content?.toIntOrNull()
                    } ?: score
                    val createdAt = obj?.get("createdAt")?.let {
                        (it as? kotlinx.serialization.json.JsonPrimitive)?.content
                    } ?: ""
                    val updatedAt = obj?.get("updatedAt")?.let {
                        (it as? kotlinx.serialization.json.JsonPrimitive)?.content
                    }
                    val attendanceObj = obj?.get("attendance") as? kotlinx.serialization.json.JsonObject
                    val attCode = attendanceObj?.get("code")?.let {
                        (it as? kotlinx.serialization.json.JsonPrimitive)?.content
                    } ?: attendanceCode
                    Result.success(VoteDto(
                        code = code,
                        score = scoreVal,
                        createdAt = createdAt,
                        updatedAt = updatedAt,
                        attendanceCode = attCode
                    ))
                }
                HttpStatusCode.Unauthorized -> Result.failure(UnauthorizedException("Sesión expirada"))
                HttpStatusCode.Forbidden -> {
                    val msg = parseErrorMessage(response, "Acceso denegado")
                    Result.failure(Exception(msg))
                }
                HttpStatusCode.Conflict -> {
                    val msg = parseErrorMessage(response, "Ya has votado en esta presentación")
                    Result.failure(Exception(msg))
                }
                else -> {
                    val msg = parseErrorMessage(response, "Error al registrar voto: ${response.status}")
                    Result.failure(Exception(msg))
                }
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(ConnectionError("Tiempo de espera agotado"))
        } catch (e: IOException) {
            Result.failure(ConnectionError("Error de conexión"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Actualizar voto existente
     * PATCH /api/v2/me/congresses/{congressCode}/votes/{voteCode}
     */
    suspend fun actualizarVoto(
        congressCode: String,
        voteCode: String,
        score: Int,
        attendanceCode: String
    ): Result<VoteDto> {
        return try {
            llamarToken()
            val request = UpdateVoteRequestDto(score = score)
            val response = client.patch("$baseUrl/api/v2/me/congresses/$congressCode/votes/$voteCode") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }

            when (response.status) {
                HttpStatusCode.OK -> {
                    val bodyText = response.bodyAsText()
                    val voteJson = json.parseToJsonElement(bodyText)
                    val obj = voteJson as? kotlinx.serialization.json.JsonObject
                    val code = obj?.get("code")?.let {
                        (it as? kotlinx.serialization.json.JsonPrimitive)?.content
                    } ?: voteCode
                    val scoreVal = obj?.get("score")?.let {
                        (it as? kotlinx.serialization.json.JsonPrimitive)?.content?.toIntOrNull()
                    } ?: score
                    val createdAt = obj?.get("createdAt")?.let {
                        (it as? kotlinx.serialization.json.JsonPrimitive)?.content
                    } ?: ""
                    val updatedAt = obj?.get("updatedAt")?.let {
                        (it as? kotlinx.serialization.json.JsonPrimitive)?.content
                    }
                    Result.success(VoteDto(
                        code = code,
                        score = scoreVal,
                        createdAt = createdAt,
                        updatedAt = updatedAt,
                        attendanceCode = attendanceCode
                    ))
                }
                HttpStatusCode.Unauthorized -> Result.failure(UnauthorizedException("Sesión expirada"))
                HttpStatusCode.Forbidden -> {
                    val msg = parseErrorMessage(response, "Acceso denegado")
                    Result.failure(Exception(msg))
                }
                else -> {
                    val msg = parseErrorMessage(response, "Error al actualizar voto: ${response.status}")
                    Result.failure(Exception(msg))
                }
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(ConnectionError("Tiempo de espera agotado"))
        } catch (e: IOException) {
            Result.failure(ConnectionError("Error de conexión"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Obtener Bytes de la Imagen QR del Participante (/api/v2/me/congresses/{congressCode}/qr)
     */
    suspend fun obtenerQrImageBytes(congressCode: String): Result<ByteArray> {
        return try {
            llamarToken()
            val response: HttpResponse = client.get("$baseUrl/api/v2/me/congresses/$congressCode/qr") {
                headers {
                    append(HttpHeaders.Accept, "image/png, */*")
                }
            }
            when (response.status) {
                HttpStatusCode.OK -> {
                    val bytes: ByteArray = response.body()
                    Result.success(bytes)
                }
                HttpStatusCode.Unauthorized -> {
                    Result.failure(UnauthorizedException("Sesión expirada o no autorizada"))
                }
                else -> {
                    val msg = parseErrorMessage(response, "Error al obtener código QR: ${response.status}")
                    Result.failure(Exception(msg))
                }
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(ConnectionError("Tiempo de espera agotado"))
        } catch (e: IOException) {
            Result.failure(ConnectionError("Error de conexión"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}