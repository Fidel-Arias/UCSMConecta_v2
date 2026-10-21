package com.ucsm.conecta.ucsmconecta.shared.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.CorsConfigurationSource
import org.springframework.web.cors.UrlBasedCorsConfigurationSource

@Configuration
class CorsConfig {

    @Bean
    fun corsConfigurationSource(): CorsConfigurationSource {
        val config = CorsConfiguration()

        // Permitir patrones de origen dinámicos para ngrok, localhost y mobile emulators
        config.allowedOriginPatterns = listOf(
            "https://ucsmconecta.org.pe",
	    "https://student.ucsmconecta.org.pe",
	    "http://localhost:*",
            "http://127.0.0.1:*",
        )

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
