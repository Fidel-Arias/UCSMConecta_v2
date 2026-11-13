package com.ucsm.conecta.ucsmconecta.shared.config

import org.springframework.mock.env.MockEnvironment
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.UrlBasedCorsConfigurationSource
import org.springframework.mock.web.MockHttpServletRequest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AllowedOriginsTest {

    private val own = listOf("https://ucsmconecta.org.pe", "https://student.ucsmconecta.org.pe", "https://api.ucsmconecta.org.pe")

    private fun origins(prod: Boolean, configured: List<String> = own): AllowedOrigins {
        val env = MockEnvironment().also { if (prod) it.setActiveProfiles("prod") }
        return AllowedOrigins(env, configured)
    }

    private fun corsFor(allowed: AllowedOrigins): CorsConfiguration {
        val source = CorsConfig(allowed).corsConfigurationSource() as UrlBasedCorsConfigurationSource
        return source.getCorsConfiguration(MockHttpServletRequest("GET", "/api/v2/me"))!!
    }

    @Test
    fun `en produccion solo estan los dominios propios, sin asterisco ni localhost ni ngrok`() {
        assertEquals(own, origins(prod = true).patterns())
    }

    @Test
    fun `fuera de produccion se suman localhost, emuladores y ngrok`() {
        val patterns = origins(prod = false).patterns()
        assertTrue(patterns.containsAll(own))
        assertTrue("http://localhost:*" in patterns && "https://*.ngrok-free.app" in patterns)
        assertFalse("*" in patterns)
    }

    @Test
    fun `un asterisco en la configuracion se ignora y los espacios se limpian`() {
        assertEquals(own, origins(prod = true, configured = listOf("*", " https://ucsmconecta.org.pe ", "", "https://student.ucsmconecta.org.pe", "https://api.ucsmconecta.org.pe")).patterns())
    }

    @Test
    fun `se puede anadir un origen por configuracion`() {
        assertTrue("https://nuevo.ucsmconecta.org.pe" in origins(prod = true, configured = own + "https://nuevo.ucsmconecta.org.pe").patterns())
    }

    @Test
    fun `CORS en produccion acepta las webs propias y rechaza cualquier otro sitio`() {
        val cors = corsFor(origins(prod = true))
        own.forEach { assertNotNull(cors.checkOrigin(it), it) }
        assertNull(cors.checkOrigin("https://evil.example"))
        assertNull(cors.checkOrigin("https://atacante.ngrok-free.app"))
        assertNull(cors.checkOrigin("http://localhost:3000"))
        assertNull(cors.checkOrigin("https://ucsmconecta.org.pe.evil.example"))
        assertTrue(cors.allowCredentials == true)
    }

    @Test
    fun `CORS fuera de produccion sigue aceptando localhost para desarrollar`() {
        val cors = corsFor(origins(prod = false))
        assertNotNull(cors.checkOrigin("http://localhost:3000"))
        assertNull(cors.checkOrigin("https://evil.example"))
    }
}
