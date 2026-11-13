package com.ucsm.conecta.ucsmconecta.shared.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.core.env.Environment
import org.springframework.core.env.Profiles
import org.springframework.stereotype.Component

/**
 * Orígenes (sitios web) autorizados a llamar al API y al WebSocket desde un navegador, para CORS y para /ws.
 *
 * Antes se aceptaba cualquier origen ("*") junto con credenciales: cualquier página, incluida una alojada en un
 * subdominio de ngrok, podía hacer peticiones como el usuario. Ahora en producción solo se aceptan los dominios propios.
 * Las apps móviles no envían cabecera Origin, así que no les afecta; las webs llaman a su propio dominio.
 *
 * Para añadir un origen sin recompilar: variable APP_CORS_ALLOWED_ORIGINS (lista separada por comas).
 */
@Component
class AllowedOrigins(
    private val environment: Environment,
    @Value("\${app.cors.allowed-origins:https://ucsmconecta.org.pe,https://student.ucsmconecta.org.pe,https://api.ucsmconecta.org.pe}")
    private val configured: List<String>
) {

    companion object {
        /** Solo fuera de producción: desarrollo local, emuladores y túneles ngrok. */
        val DEVELOPMENT_PATTERNS = listOf(
            "http://localhost:*",
            "http://127.0.0.1:*",
            "http://10.0.2.2:*",
            "https://*.ngrok-free.app",
            "https://*.ngrok.io"
        )
    }

    private val production: Boolean = environment.acceptsProfiles(Profiles.of("prod"))

    fun patterns(): List<String> {
        val own = configured.map { it.trim() }.filter { it.isNotEmpty() && it != "*" }
        return if (production) own else own + DEVELOPMENT_PATTERNS
    }
}
