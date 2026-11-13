package com.ucsm.conecta.ucsmconecta.shared.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

/**
 * Orígenes (sitios web) autorizados a llamar al API y al WebSocket desde un navegador, para CORS y para /ws.
 *
 * Solo los dominios propios: nada de "*", túneles ni localhost en el código. Las apps móviles no envían cabecera Origin
 * y las webs llaman a su propio dominio, así que no les afecta.
 *
 * Para añadir un origen sin recompilar: variable APP_CORS_ALLOWED_ORIGINS (lista separada por comas). En desarrollo
 * local, application-dev.yml añade localhost.
 */
@Component
class AllowedOrigins(
    @Value("\${app.cors.allowed-origins:https://ucsmconecta.org.pe,https://student.ucsmconecta.org.pe,https://api.ucsmconecta.org.pe}")
    private val configured: List<String>
) {

    /** Un "*" suelto se descarta: aceptar cualquier origen junto con credenciales es justo lo que se quiere evitar. */
    fun patterns(): List<String> = configured.map { it.trim() }.filter { it.isNotEmpty() && it != "*" }
}
