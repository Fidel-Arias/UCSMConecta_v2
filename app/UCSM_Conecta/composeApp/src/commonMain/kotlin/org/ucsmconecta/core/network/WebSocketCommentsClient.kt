package org.ucsmconecta.core.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.webSocketSession
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.ucsmconecta.core.BuildConfig
import org.ucsmconecta.core.security.TokenStorage
import org.ucsmconecta.data.model.me.CongressCommentSocketEventDto

/**
 * Cliente WebSocket / STOMP para sincronización en tiempo real de comentarios por congreso (/topic/congresses/{code}/comments).
 * Conecta a ws://.../ws, autentica via Bearer Token y escucha eventos broadcast en tiempo real.
 */
class WebSocketCommentsClient(
    private val httpClient: HttpClient,
    private val tokenStorage: TokenStorage
) {
    private val json = Json {
        prettyPrint = true
        isLenient = true
        ignoreUnknownKeys = true
    }

    private val _eventsFlow = MutableSharedFlow<CongressCommentSocketEventDto>(extraBufferCapacity = 64)
    val eventsFlow: SharedFlow<CongressCommentSocketEventDto> = _eventsFlow.asSharedFlow()

    private val _registrationEventsFlow = MutableSharedFlow<org.ucsmconecta.data.model.me.PresentationRegistrationSocketEventDto>(extraBufferCapacity = 64)
    val registrationEventsFlow: SharedFlow<org.ucsmconecta.data.model.me.PresentationRegistrationSocketEventDto> = _registrationEventsFlow.asSharedFlow()

    private var connectionJob: Job? = null
    private var currentCongressCode: String? = null

    /**
     * Inicia conexión STOMP y suscripción en tiempo real para el congreso seleccionado.
     */
    fun connect(congressCode: String) {
        if (currentCongressCode == congressCode && connectionJob?.isActive == true) return
        disconnect()
        currentCongressCode = congressCode

        connectionJob = CoroutineScope(Dispatchers.IO).launch {
            var backoffMs = 1000L
            while (isActive && currentCongressCode == congressCode) {
                try {
                    val token = tokenStorage.getAccessToken() ?: run {
                        delay(2000L)
                        return@launch
                    }

                    val baseWsUrl = BuildConfig.BASE_URL
                        .replace("http://", "ws://")
                        .replace("https://", "wss://")
                        .trimEnd('/')

                    val wsEndpoint = "$baseWsUrl/ws"

                    val session = httpClient.webSocketSession(wsEndpoint)
                    try {
                        backoffMs = 1000L // Reset backoff tras apretón de manos exitoso

                        // Enviar frame STOMP CONNECT
                        val connectFrame = "CONNECT\naccept-version:1.1,1.2\nAuthorization:Bearer $token\npass-token:$token\ntoken:$token\n\n\u0000"
                        session.send(Frame.Text(connectFrame))

                        var isSubscribed = false

                        for (frame in session.incoming) {
                            if (frame is Frame.Text) {
                                val text = frame.readText()

                                if (!isSubscribed && (text.startsWith("CONNECTED") || text.contains("CONNECTED"))) {
                                    isSubscribed = true
                                    val subFrame = "SUBSCRIBE\nid:sub-comments\ndestination:/topic/congresses/$congressCode/comments\n\n\u0000"
                                    session.send(Frame.Text(subFrame))
                                    val subRegFrame = "SUBSCRIBE\nid:sub-registrations\ndestination:/topic/congresses/$congressCode/registrations\n\n\u0000"
                                    session.send(Frame.Text(subRegFrame))
                                } else if (text.startsWith("MESSAGE") || text.contains("MESSAGE")) {
                                    val jsonPayload = extractJsonPayload(text)
                                    if (jsonPayload != null) {
                                        if (jsonPayload.contains("\"sessionCode\"") || jsonPayload.contains("\"registeredCount\"")) {
                                            try {
                                                val regEvent = json.decodeFromString<org.ucsmconecta.data.model.me.PresentationRegistrationSocketEventDto>(jsonPayload)
                                                _registrationEventsFlow.emit(regEvent)
                                            } catch (_: Exception) {}
                                        } else {
                                            try {
                                                val socketEvent = json.decodeFromString<CongressCommentSocketEventDto>(jsonPayload)
                                                _eventsFlow.emit(socketEvent)
                                            } catch (_: Exception) {}
                                        }
                                    }
                                }
                            }
                        }
                    } finally {
                        try {
                            session.close()
                        } catch (_: Exception) {}
                    }
                } catch (_: Exception) {
                    // Ignorar error de red y reintentar
                }

                delay(backoffMs)
                backoffMs = (backoffMs * 2).coerceAtMost(10000L)
            }
        }
    }

    /**
     * Cancela la conexión activa del WebSocket.
     */
    fun disconnect() {
        connectionJob?.cancel()
        connectionJob = null
        currentCongressCode = null
    }

    /**
     * Extrae el cuerpo JSON después de la doble línea de separación del mensaje STOMP.
     */
    private fun extractJsonPayload(stompText: String): String? {
        val parts = stompText.split("\n\n", "\r\n\r\n", limit = 2)
        if (parts.size >= 2) {
            val rawPayload = parts[1].trimEnd('\u0000', '\n', '\r', ' ')
            if (rawPayload.startsWith("{") && rawPayload.endsWith("}")) {
                return rawPayload
            }
        }
        return null
    }
}
