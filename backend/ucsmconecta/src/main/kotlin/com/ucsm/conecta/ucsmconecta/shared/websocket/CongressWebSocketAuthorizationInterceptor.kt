package com.ucsm.conecta.ucsmconecta.shared.websocket


import com.ucsm.conecta.ucsmconecta.shared.security.authorization.CongressAuthorizationService
import org.springframework.messaging.Message
import org.springframework.messaging.MessageChannel
import org.springframework.messaging.simp.stomp.StompCommand
import org.springframework.messaging.simp.stomp.StompHeaderAccessor
import org.springframework.messaging.support.ChannelInterceptor
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Component
import java.util.UUID

import org.springframework.core.convert.converter.Converter
import org.springframework.security.authentication.AbstractAuthenticationToken
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtDecoder

@Component
class CongressWebSocketAuthorizationInterceptor(

    private val congressAuthorizationService:
    CongressAuthorizationService,

    private val jwtDecoder:
    JwtDecoder,

    private val jwtAuthenticationConverter:
    Converter<Jwt, AbstractAuthenticationToken>

) : ChannelInterceptor {

    companion object {

        private val COMMENT_DESTINATION =
            Regex(
                "^/topic/congresses/" +
                        "([0-9a-fA-F]{8}-" +
                        "[0-9a-fA-F]{4}-" +
                        "[0-9a-fA-F]{4}-" +
                        "[0-9a-fA-F]{4}-" +
                        "[0-9a-fA-F]{12})" +
                        "/comments$"
            )

        private val REGISTRATION_DESTINATION =
            Regex(
                "^/topic/congresses/" +
                        "([0-9a-fA-F]{8}-" +
                        "[0-9a-fA-F]{4}-" +
                        "[0-9a-fA-F]{4}-" +
                        "[0-9a-fA-F]{4}-" +
                        "[0-9a-fA-F]{12})" +
                        "/registrations$"
            )
    }

    override fun preSend(
        message: Message<*>,
        channel: MessageChannel
    ): Message<*> {

        val accessor =
            StompHeaderAccessor
                .getAccessor(
                    message,
                    StompHeaderAccessor::class.java
                )
                ?: return message

        when (accessor.command) {

            StompCommand.CONNECT -> {
                authenticateConnect(
                    accessor
                )
            }

            StompCommand.SUBSCRIBE -> {
                authorizeSubscription(
                    accessor
                )
            }

            StompCommand.SEND -> {
                authorizeSend(
                    accessor
                )
            }

            else -> {
                // DISCONNECT, ACK, etc.
            }
        }

        return message
    }

    private fun authenticateConnect(
        accessor: StompHeaderAccessor
    ) {
        if (accessor.user != null) return

        val rawToken = extractToken(accessor) ?: return

        try {
            val jwt = jwtDecoder.decode(rawToken)
            val auth = jwtAuthenticationConverter.convert(jwt)
            if (auth != null) {
                accessor.user = auth
            }
        } catch (_: Exception) {
            // Unauthenticated CONNECT
        }
    }

    private fun extractToken(
        accessor: StompHeaderAccessor
    ): String? {
        val authHeader =
            accessor.getFirstNativeHeader("Authorization")
                ?: accessor.getFirstNativeHeader("authorization")
                ?: accessor.getFirstNativeHeader("pass-token")
                ?: accessor.getFirstNativeHeader("token")
                ?: accessor.getFirstNativeHeader("access_token")

        if (!authHeader.isNullOrBlank()) {
            return authHeader.removePrefix("Bearer ").removePrefix("bearer ").trim()
        }

        return null
    }

    private fun authorizeSubscription(
        accessor: StompHeaderAccessor
    ) {

        val authentication =
            getAuthentication(
                accessor
            )

        val destination =
            accessor.destination
                ?: throw AccessDeniedException(
                    "Destino STOMP requerido"
                )

        /*
         * Por ahora solamente controlamos los topics
         * pertenecientes a congresos.
         *
         * Si alguien intenta utilizar una ruta de congreso
         * que no reconocemos, la rechazamos.
         */
        if (
            destination.startsWith(
                "/topic/congresses/"
            )
        ) {

            val match =
                COMMENT_DESTINATION.matchEntire(destination)
                    ?: REGISTRATION_DESTINATION.matchEntire(destination)
                    ?: throw AccessDeniedException(
                        "Destino STOMP no permitido"
                    )

            val congressCode =
                try {
                    UUID.fromString(
                        match.groupValues[1]
                    )
                } catch (_: IllegalArgumentException) {
                    throw AccessDeniedException(
                        "Código de congreso inválido"
                    )
                }

            val allowed =
                congressAuthorizationService
                    .canAccessCongressComments(
                        congressCode,
                        authentication
                    )

            if (!allowed) {
                throw AccessDeniedException(
                    "No tiene acceso a las transmisiones de comentarios de este congreso"
                )
            }

            return
        }

        /*
         * Aplicamos default deny a otros /topic.
         *
         * Así no dejamos accidentalmente topics nuevos
         * expuestos en el futuro.
         */
        if (
            destination.startsWith(
                "/topic/"
            )
        ) {
            throw AccessDeniedException(
                "Suscripción STOMP no permitida"
            )
        }
    }

    private fun authorizeSend(
        accessor: StompHeaderAccessor
    ) {

        /*
         * Todavía NO tenemos @MessageMapping.
         *
         * Los clientes no deben enviar comandos
         * mediante STOMP por ahora.
         */
        val destination =
            accessor.destination

        if (
            destination != null &&
            destination.startsWith("/app/")
        ) {
            throw AccessDeniedException(
                "El envío de mensajes STOMP no está habilitado"
            )
        }
    }

    private fun getAuthentication(
        accessor: StompHeaderAccessor
    ): Authentication {

        val principal =
            accessor.user
                ?: throw AccessDeniedException(
                    "Usuario WebSocket no autenticado"
                )

        val authentication =
            principal as? Authentication
                ?: throw AccessDeniedException(
                    "Principal WebSocket inválido"
                )

        if (
            !authentication.isAuthenticated
        ) {
            throw AccessDeniedException(
                "Usuario WebSocket no autenticado"
            )
        }

        return authentication
    }
}