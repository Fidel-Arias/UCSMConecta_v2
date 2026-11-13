package com.ucsm.conecta.ucsmconecta.shared.websocket

import org.springframework.context.annotation.Configuration
import org.springframework.messaging.simp.config.MessageBrokerRegistry
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker
import org.springframework.web.socket.config.annotation.StompEndpointRegistry
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer
import org.springframework.messaging.simp.config.ChannelRegistration

@Configuration
@EnableWebSocketMessageBroker
class WebSocketConfig(
    private val allowedOrigins:
    com.ucsm.conecta.ucsmconecta.shared.config.AllowedOrigins,

    private val congressWebSocketAuthorizationInterceptor:
    CongressWebSocketAuthorizationInterceptor
) : WebSocketMessageBrokerConfigurer {

    override fun configureMessageBroker(
        registry: MessageBrokerRegistry
    ) {

        /*
         * Servidor → clientes.
         *
         * Ejemplo:
         * /topic/congresses/{congressCode}/comments
         */
        registry.enableSimpleBroker(
            "/topic"
        )

        /*
         * Cliente → servidor.
         *
         * Todavía no tendremos @MessageMapping,
         * pero dejamos preparada la convención.
         */
        registry.setApplicationDestinationPrefixes(
            "/app"
        )
    }

    override fun registerStompEndpoints(
        registry: StompEndpointRegistry
    ) {

        registry.addEndpoint(
            "/ws"
        )
            .setAllowedOriginPatterns(
                *allowedOrigins.patterns().toTypedArray()
            )
    }

    override fun configureClientInboundChannel(
        registration: ChannelRegistration
    ) {

        registration.interceptors(
            congressWebSocketAuthorizationInterceptor
        )
    }
}