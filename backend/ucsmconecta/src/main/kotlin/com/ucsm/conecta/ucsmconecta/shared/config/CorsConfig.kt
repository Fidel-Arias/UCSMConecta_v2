package com.ucsm.conecta.ucsmconecta.shared.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.CorsConfigurationSource
import org.springframework.web.cors.UrlBasedCorsConfigurationSource

@Configuration
class CorsConfig(
    private val allowedOrigins: AllowedOrigins
) {

    @Bean
    fun corsConfigurationSource(): CorsConfigurationSource {
        val config = CorsConfiguration()

        // Solo los dominios propios en producción (ver AllowedOrigins); en desarrollo, además localhost y ngrok
        config.allowedOriginPatterns = allowedOrigins.patterns()

        config.allowedMethods = listOf(
            "GET",
            "POST",
            "PUT",
            "PATCH",
            "DELETE",
            "OPTIONS"
        )

        config.allowedHeaders = listOf(
            "Authorization",
            "Accept",
            "Content-Type",
            "X-XSRF-TOKEN",
            "ngrok-skip-browser-warning",
            "X-Requested-With"
        )

        config.exposedHeaders = listOf(
            "X-XSRF-TOKEN",
            "Location"
        )

        config.allowCredentials = true
        config.maxAge = 3600

        val source = UrlBasedCorsConfigurationSource()
        source.registerCorsConfiguration("/**", config)

        return source
    }
}
