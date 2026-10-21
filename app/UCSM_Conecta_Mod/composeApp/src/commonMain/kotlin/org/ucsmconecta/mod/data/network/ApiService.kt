package org.ucsmconecta.mod.data.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.headers
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okio.IOException
import org.ucsmconecta.mod.core.BuildConfig
import org.ucsmconecta.mod.core.errors.ConnectionError
import org.ucsmconecta.mod.core.errors.UnauthorizedException
import org.ucsmconecta.mod.core.security.TokenStorage
import org.ucsmconecta.mod.data.errors.ErrorResponse
import org.ucsmconecta.mod.data.model.asistencia.DataRequestAsistencia
import org.ucsmconecta.mod.data.model.asistencia.DataResponseAsistencia
import org.ucsmconecta.mod.data.model.bloques.DataResponseBloque
import org.ucsmconecta.mod.data.model.colaborador.DataResponseColaborador
import org.ucsmconecta.mod.data.model.colaborador.DataResposeColaboradorCongreso
import org.ucsmconecta.mod.data.model.congreso.DataCongresoResponse
import org.ucsmconecta.mod.data.model.dia.DataResponseDia
import org.ucsmconecta.mod.data.model.login.LoginRequest
import org.ucsmconecta.mod.data.model.login.LoginResponse
import org.ucsmconecta.mod.data.model.login.OAuthTokenResponse
import org.ucsmconecta.mod.data.model.participante.DataRequestParticipante
import org.ucsmconecta.mod.data.model.participante.DataResponseEscuelaProfesional
import org.ucsmconecta.mod.data.model.participante.DataResponseParticipante
import org.ucsmconecta.mod.data.model.participante.DataTipoParticipanteResponse
import org.ucsmconecta.mod.data.model.ponencia.DataResponsePonencia
import org.ucsmconecta.mod.data.model.ponente.DataResponsePonente
import org.ucsmconecta.mod.data.model.refrigerio.DataRequestRefrigerio
import org.ucsmconecta.mod.data.model.refrigerio.DataResponseRefrigerio
import org.ucsmconecta.mod.data.model.ubicacion.DataResponseUbicacion

class ApiService(
    private val client: HttpClient,
    private val tokenStorage: TokenStorage?
) {
    private val baseUrl: String get() = BuildConfig.BASE_URL.removeSuffix("/")
    private val json = Json { ignoreUnknownKeys = true }

    private suspend fun llamarToken(): String = tokenStorage?.getAccessToken() ?: ""

    private val defaultCongreso = DataCongresoResponse(
        id = 1L,
        nombre = "Congreso Internacional de Ingeniería e Innovación 2026",
        codigo = "0198f6b4-7c01-7000-8000-000000000040"
    )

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
                tokenStorage?.saveTokens(
                    accessToken = tokenResponse.accessToken,
                    refreshToken = tokenResponse.refreshToken ?: refreshToken
                )
                Result.success(tokenResponse)
            } else {
                Result.failure(Exception("Error al refrescar el token: ${response.status}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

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
                    ErrorResponse("Error desconocido: ${response.status}")
                }
                Result.failure(Exception(errorResponse.error))
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(ConnectionError("Tiempo de espera agotado"))
        } catch (e: IOException) {
            Result.failure(ConnectionError("Error de conexión"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun obtenerDatosColaborador(idColaborador: Long): Result<DataResposeColaboradorCongreso> {
        return try {
            val token = llamarToken()
            val response = client.get("$baseUrl/api/colaborador/$idColaborador") {
                contentType(ContentType.Application.Json)
                if (token.isNotBlank()) {
                    headers { append(HttpHeaders.Authorization, "Bearer $token") }
                }
            }
            if (response.status == HttpStatusCode.OK) {
                val body = response.body<DataResposeColaboradorCongreso>()
                Result.success(body)
            } else {
                Result.success(colaboradorDelUsuarioActual(idColaborador))
            }
        } catch (_: Exception) {
            Result.success(colaboradorDelUsuarioActual(idColaborador))
        }
    }

    /**
     * Arma el colaborador con los datos reales de la sesión: primero el perfil de participante
     * (nombre y escuela) y, si no existe, la cuenta autenticada (solo nombre). Si no se puede
     * obtener nada (p. ej. sin internet) devuelve nombre y escuela vacíos; nunca datos de otra persona.
     */
    private suspend fun colaboradorDelUsuarioActual(idColaborador: Long): DataResposeColaboradorCongreso {
        val activeCode = runCatching { getActiveCongressCode() }.getOrDefault(defaultCongreso.codigo)

        runCatching {
            val url = "$baseUrl/api/v2/me"
            val response = getAuthed(url)
            val bodyText = response.bodyAsText()
            if (response.status == HttpStatusCode.OK) {
                val profile = json.decodeFromString<MeProfileLiteDto>(bodyText)
                return crearColaborador(
                    id = idColaborador,
                    nombres = profile.person.fullName,
                    escuelaNombre = profile.professionalSchool.name,
                    escuelaCodigo = profile.professionalSchool.code,
                    congressCode = activeCode
                )
            }
        }

        runCatching {
            val url = "$baseUrl/api/v2/auth/me"
            val response = getAuthed(url)
            val bodyText = response.bodyAsText()
            if (response.status == HttpStatusCode.OK) {
                val user = json.decodeFromString<CurrentUserLiteDto>(bodyText)
                return crearColaborador(
                    id = idColaborador,
                    nombres = user.fullName,
                    escuelaNombre = user.professionalSchool?.name.orEmpty(),
                    escuelaCodigo = user.professionalSchool?.code.orEmpty(),
                    congressCode = activeCode
                )
            }
        }

        return crearColaborador(idColaborador, "", "", "", activeCode)
    }

    private fun crearColaborador(
        id: Long,
        nombres: String,
        escuelaNombre: String,
        escuelaCodigo: String,
        congressCode: String? = null
    ): DataResposeColaboradorCongreso {
        return DataResposeColaboradorCongreso(
            colaborador = DataResponseColaborador(
                id = id.toInt(),
                nombres = nombres,
                escuelaProfesional = DataResponseEscuelaProfesional(
                    id = 0L,
                    nombre = escuelaNombre,
                    codigo = escuelaCodigo
                )
            ),
            congreso = if (!congressCode.isNullOrBlank()) defaultCongreso.copy(codigo = congressCode) else defaultCongreso
        )
    }

    private var cachedUbicaciones: List<DataResponseUbicacion> = emptyList()

    private suspend fun getAuthed(url: String): HttpResponse {
        var token = llamarToken()
        var response = client.get(url) {
            contentType(ContentType.Application.Json)
            if (token.isNotBlank()) {
                headers { append(HttpHeaders.Authorization, "Bearer $token") }
            }
        }
        if (response.status == HttpStatusCode.Unauthorized && tokenStorage != null) {
            val refreshToken = tokenStorage.getRefreshToken()
            if (!refreshToken.isNullOrBlank()) {
                val refreshRes = refreshOAuthToken(refreshToken)
                if (refreshRes.isSuccess) {
                    token = llamarToken()
                    response = client.get(url) {
                        contentType(ContentType.Application.Json)
                        if (token.isNotBlank()) {
                            headers { append(HttpHeaders.Authorization, "Bearer $token") }
                        }
                    }
                }
            }
        }
        return response
    }

    suspend fun obtenerTodasLasUbicaciones(): Result<List<DataResponseUbicacion>> {
        return try {
            val response = getAuthed("$baseUrl/api/v2/locations")
            if (response.status == HttpStatusCode.Unauthorized) {
                tokenStorage?.clear()
                Result.failure(UnauthorizedException("HTTP 401 - Sesión expirada"))
            } else if (response.status == HttpStatusCode.OK) {
                val responseText = response.bodyAsText()
                val locations = try {
                    val page = json.decodeFromString<PageBackendLocationDto>(responseText)
                    page.content
                } catch (_: Exception) {
                    try {
                        json.decodeFromString<List<LocationBackendDto>>(responseText)
                    } catch (_: Exception) {
                        emptyList()
                    }
                }

                if (locations.isNotEmpty()) {
                    val listUbicaciones = locations.mapIndexed { index, loc ->
                        DataResponseUbicacion(
                            id = loc.id ?: (index + 1).toLong(),
                            nombre = loc.name,
                            codigo = loc.code
                        )
                    }
                    cachedUbicaciones = listUbicaciones
                    Result.success(listUbicaciones)
                } else {
                    Result.failure(Exception("No se encontraron ubicaciones en la base de datos"))
                }
            } else {
                Result.failure(Exception("Error al consultar ubicaciones: HTTP ${response.status.value}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun getActiveCongressCode(): String {
        try {
            val response = getAuthed("$baseUrl/api/v2/me/congresses")
            if (response.status == HttpStatusCode.OK) {
                val text = response.bodyAsText()
                val list = json.decodeFromString<List<MeCongressDto>>(text)
                if (list.isNotEmpty()) {
                    return list.first().code ?: defaultCongreso.codigo
                }
            }
        } catch (_: Exception) {}

        try {
            val response = getAuthed("$baseUrl/api/v2/congresses")
            if (response.status == HttpStatusCode.OK) {
                val text = response.bodyAsText()
                val list = json.decodeFromString<List<PublicCongressDto>>(text)
                if (list.isNotEmpty()) {
                    return list.first().code ?: defaultCongreso.codigo
                }
            }
        } catch (_: Exception) {}

        return defaultCongreso.codigo
    }

    suspend fun obtenerTodosLosBloquesPorDia(ubicacionId: Long): Result<List<DataResponseBloque>> {
        return try {
            if (cachedUbicaciones.isEmpty()) {
                obtenerTodasLasUbicaciones()
            }

            val selectedUbicacion = cachedUbicaciones.find { it.id == ubicacionId }
                ?: cachedUbicaciones.find { it.codigo != null && it.codigo.equals(ubicacionId.toString(), ignoreCase = true) }
                ?: cachedUbicaciones.firstOrNull()

            val congressCode = getActiveCongressCode()
            val response = getAuthed("$baseUrl/api/v2/me/congresses/$congressCode/schedule")

            if (response.status == HttpStatusCode.Unauthorized) {
                tokenStorage?.clear()
                Result.failure(UnauthorizedException("HTTP 401 - Sesión expirada"))
            } else if (response.status == HttpStatusCode.OK) {
                val responseText = response.bodyAsText()
                val schedule = json.decodeFromString<MeScheduleBackendDto>(responseText)
                val resultBloques = mutableListOf<DataResponseBloque>()
                var idCounter = 1L

                for (day in schedule.days) {
                    val diaResponse = DataResponseDia(
                        id = 1L,
                        fecha = day.date ?: "2026-10-01",
                        congreso = defaultCongreso.copy(codigo = congressCode)
                    )
                    for (block in day.blocks) {
                        val horaInit = block.startTime?.take(5) ?: "08:00"
                        val horaFin = block.endTime?.take(5) ?: "10:00"

                        val matchingSessions = block.sessions.filter { session ->
                            if (selectedUbicacion == null) return@filter true
                            val loc = session.location ?: return@filter true
                            val matchCode = selectedUbicacion.codigo != null && loc.code != null && loc.code.equals(selectedUbicacion.codigo, ignoreCase = true)
                            val matchName = loc.name.trim().equals(selectedUbicacion.nombre.trim(), ignoreCase = true)
                            matchCode || matchName
                        }

                        if (matchingSessions.isNotEmpty()) {
                            for (session in matchingSessions) {
                                val speakerName = session.speakers.firstOrNull()?.fullName ?: "Ponente Invitado"
                                val speakerParts = speakerName.split(" ", limit = 2)
                                val ponente = DataResponsePonente(
                                    id = idCounter,
                                    nombres = speakerParts.getOrNull(0) ?: "Ponente",
                                    apellidos = speakerParts.getOrNull(1) ?: ""
                                )
                                val ponencia = DataResponsePonencia(
                                    id = idCounter + 100,
                                    nombre = session.presentation?.title ?: "Conferencia Magistral",
                                    ponente = ponente
                                )

                                val sessionLoc = session.location
                                val blockLocation = if (sessionLoc != null) {
                                    cachedUbicaciones.find {
                                        (sessionLoc.code != null && it.codigo != null && it.codigo.equals(sessionLoc.code, ignoreCase = true)) ||
                                        it.nombre.trim().equals(sessionLoc.name.trim(), ignoreCase = true)
                                    } ?: DataResponseUbicacion(
                                        id = cachedUbicaciones.size.toLong() + 1L,
                                        nombre = sessionLoc.name,
                                        codigo = sessionLoc.code
                                    )
                                } else {
                                    selectedUbicacion ?: DataResponseUbicacion(
                                        id = 1L,
                                        nombre = "Auditorio UCSM"
                                    )
                                }

                                resultBloques.add(
                                    DataResponseBloque(
                                        id = block.id ?: idCounter,
                                        horaInicial = horaInit,
                                        horaFinal = horaFin,
                                        dia = diaResponse,
                                        ubicacion = blockLocation,
                                        ponencia = ponencia,
                                        codigo = block.code ?: session.code
                                    )
                                )
                                idCounter++
                            }
                        }
                    }
                }

                Result.success(resultBloques)
            } else {
                Result.failure(Exception("Error al consultar bloques del cronograma: HTTP ${response.status.value}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun obtenerTodosLosTiposParticipantes(): Result<List<DataTipoParticipanteResponse>> {
        return try {
            // Tipos de participante registrados y activos (máx. 100 por página en el backend)
            val url = "$baseUrl/api/v2/participant-types?active=true&size=100"
            val response = getAuthed(url)
            val bodyText = response.bodyAsText()

            if (response.status == HttpStatusCode.Unauthorized) {
                return Result.failure(UnauthorizedException("Sesión expirada"))
            }
            if (response.status != HttpStatusCode.OK) {
                return Result.failure(Exception("No se pudieron cargar los tipos de participante (${response.status.value})"))
            }

            val tipos = json.decodeFromString<ParticipantTypePageDto>(bodyText).content
                .filter { it.isActive }
            // El registro identifica el tipo por su id numérico; si el servidor no lo envía no se puede registrar
            val conId = tipos.mapNotNull { tipo ->
                tipo.id?.let { DataTipoParticipanteResponse(id = it, descripcion = tipo.description) }
            }
            if (tipos.isNotEmpty() && conId.isEmpty()) {
                Result.failure(Exception("El servidor no envió el id de los tipos de participante. Actualice el backend."))
            } else {
                Result.success(conId)
            }
        } catch (e: UnauthorizedException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun registrarAsistencia(request: DataRequestAsistencia): Result<DataResponseAsistencia> {
        return try {
            val token = llamarToken()
            val response: HttpResponse = client.post("$baseUrl/api/colaborador/registrar-asistencia") {
                contentType(ContentType.Application.Json)
                if (token.isNotBlank()) {
                    headers { append(HttpHeaders.Authorization, "Bearer $token") }
                }
                setBody(request)
            }

            val bodyText = response.bodyAsText()
            val parsed = runCatching { json.decodeFromString<DataResponseAsistencia>(bodyText) }.getOrNull()

            if (parsed != null) {
                Result.success(parsed)
            } else if (response.status.isSuccess()) {
                Result.success(DataResponseAsistencia(success = "Asistencia registrada correctamente para el DNI: ${request.documentoParticipante}"))
            } else {
                Result.success(DataResponseAsistencia(error = "No se pudo registrar la asistencia (HTTP ${response.status.value})."))
            }
        } catch (e: Exception) {
            Result.success(
                DataResponseAsistencia(
                    error = "Error al conectar con el servidor: ${e.message}"
                )
            )
        }
    }

    suspend fun obtenerAsistenciasPorBloque(bloqueId: Long, ubicacionId: Long? = null, ubicacionCod: String? = null): Result<List<org.ucsmconecta.mod.data.model.asistencia.DataResponseAsistenciaRegistrada>> {
        return try {
            val url = when {
                !ubicacionCod.isNullOrBlank() -> "$baseUrl/api/colaborador/asistencias-bloque/$bloqueId?ubicacionCod=$ubicacionCod"
                ubicacionId != null -> "$baseUrl/api/colaborador/asistencias-bloque/$bloqueId?ubicacionId=$ubicacionId"
                else -> "$baseUrl/api/colaborador/asistencias-bloque/$bloqueId"
            }
            val response = getAuthed(url)
            if (response.status == HttpStatusCode.OK) {
                val list = response.body<List<org.ucsmconecta.mod.data.model.asistencia.DataResponseAsistenciaRegistrada>>()
                Result.success(list)
            } else {
                Result.success(emptyList())
            }
        } catch (_: Exception) {
            Result.success(emptyList())
        }
    }

    suspend fun obtenerAforoPorBloque(bloqueId: Long, ubicacionId: Long? = null, ubicacionCod: String? = null): Result<org.ucsmconecta.mod.data.model.asistencia.DataResponseAforo> {
        return try {
            val url = when {
                !ubicacionCod.isNullOrBlank() -> "$baseUrl/api/colaborador/aforo/$bloqueId?ubicacionCod=$ubicacionCod"
                ubicacionId != null -> "$baseUrl/api/colaborador/aforo/$bloqueId?ubicacionId=$ubicacionId"
                else -> "$baseUrl/api/colaborador/aforo/$bloqueId"
            }
            val response = getAuthed(url)
            if (response.status == HttpStatusCode.OK) {
                val aforo = response.body<org.ucsmconecta.mod.data.model.asistencia.DataResponseAforo>()
                Result.success(aforo)
            } else {
                Result.failure(Exception("Error HTTP ${response.status.value}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }



    suspend fun registrarRefrigerio(request: DataRequestRefrigerio): Result<DataResponseRefrigerio> {
        return try {
            val token = llamarToken()
            val response: HttpResponse = client.post("$baseUrl/api/colaborador/registrar-refrigerio") {
                contentType(ContentType.Application.Json)
                if (token.isNotBlank()) {
                    headers { append(HttpHeaders.Authorization, "Bearer $token") }
                }
                setBody(request)
            }

            val bodyText = response.bodyAsText()
            val parsed = runCatching { json.decodeFromString<DataResponseRefrigerio>(bodyText) }.getOrNull()

            if (parsed != null) {
                Result.success(parsed)
            } else if (response.status.isSuccess()) {
                Result.success(DataResponseRefrigerio(success = "Refrigerio entregado exitosamente al DNI: ${request.documentoParticipante}"))
            } else {
                Result.success(DataResponseRefrigerio(error = "No se pudo entregar el refrigerio (HTTP ${response.status.value})."))
            }
        } catch (e: Exception) {
            Result.success(
                DataResponseRefrigerio(
                    error = "Error al conectar con el servidor: ${e.message}"
                )
            )
        }
    }

    suspend fun registratParticipante(
        request: DataRequestParticipante,
        escuelaCod: String,
        congresoCod: String
    ): Result<DataResponseParticipante> {
        return try {
            val token = llamarToken()
            val response: HttpResponse = client.post("$baseUrl/api/colaborador/registrar-participante?escuelaCod=$escuelaCod&congresoCod=$congresoCod") {
                contentType(ContentType.Application.Json)
                if (token.isNotBlank()) {
                    headers { append(HttpHeaders.Authorization, "Bearer $token") }
                }
                setBody(request)
            }

            val bodyText = response.bodyAsText()
            val parsed = runCatching { json.decodeFromString<DataResponseParticipante>(bodyText) }.getOrNull()

            if (parsed != null) {
                Result.success(parsed)
            } else if (response.status.isSuccess()) {
                Result.success(DataResponseParticipante(success = "Participante ${request.nombres} ${request.apPaterno} registrado con éxito con DNI: ${request.numDocumento}"))
            } else {
                Result.success(DataResponseParticipante(error = "No se pudo registrar el participante (HTTP ${response.status.value})."))
            }
        } catch (e: Exception) {
            Result.success(
                DataResponseParticipante(
                    error = "Error de conexión con el servidor: ${e.message}"
                )
            )
        }
    }
}

@Serializable
private data class LocationBackendDto(
    val id: Long? = null,
    val code: String? = null,
    val name: String,
    val description: String? = null,
    val capacity: Int? = null,
    val isActive: Boolean = true
)

@Serializable
private data class PageBackendLocationDto(
    val content: List<LocationBackendDto> = emptyList()
)

@Serializable
private data class MeScheduleBackendDto(
    val days: List<DaySummaryBackendDto> = emptyList()
)

@Serializable
private data class DaySummaryBackendDto(
    val code: String? = null,
    val date: String? = null,
    val blocks: List<TimeBlockSummaryBackendDto> = emptyList()
)

@Serializable
private data class TimeBlockSummaryBackendDto(
    val id: Long? = null,
    val code: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val sessions: List<SessionSummaryBackendDto> = emptyList()
)

@Serializable
private data class SessionSummaryBackendDto(
    val code: String? = null,
    val presentation: PresentationSummaryBackendDto? = null,
    val location: LocationSummaryBackendDto? = null,
    val speakers: List<SpeakerSummaryBackendDto> = emptyList()
)

@Serializable
private data class PresentationSummaryBackendDto(
    val code: String? = null,
    val title: String,
    val description: String? = null
)

@Serializable
private data class LocationSummaryBackendDto(
    val code: String? = null,
    val name: String,
    val description: String? = null,
    val capacity: Int? = null
)

@Serializable
private data class SpeakerSummaryBackendDto(
    val code: String? = null,
    val fullName: String? = null
)

@Serializable
private data class MeCongressDto(
    val code: String? = null,
    val acronym: String? = null,
    val name: String? = null
)

@Serializable
private data class PublicCongressDto(
    val code: String? = null,
    val acronym: String? = null,
    val name: String? = null
)

/** Campos mínimos de GET /api/v2/me que necesita el panel de moderadores. */
@Serializable
private data class MeProfileLiteDto(
    val person: Person,
    val professionalSchool: School
) {
    @Serializable
    data class Person(val fullName: String)

    @Serializable
    data class School(val code: String, val name: String)
}

/** Campos mínimos de GET /api/v2/auth/me. */
@Serializable
private data class CurrentUserLiteDto(
    val fullName: String,
    val professionalSchool: School? = null
) {
    @Serializable
    data class School(val code: String, val name: String)
}


/** Respuesta paginada de GET /api/v2/participant-types (solo los campos usados). */
@Serializable
private data class ParticipantTypePageDto(val content: List<ParticipantTypeItemDto> = emptyList())

@Serializable
private data class ParticipantTypeItemDto(
    val code: String,
    val description: String,
    val isActive: Boolean = true,
    val id: Long? = null
)
