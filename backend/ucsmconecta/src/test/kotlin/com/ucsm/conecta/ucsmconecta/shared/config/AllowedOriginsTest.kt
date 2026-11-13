package com.ucsm.conecta.ucsmconecta.shared.config

import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.UrlBasedCorsConfigurationSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AllowedOriginsTest {

    private val own = listOf("https://ucsmconecta.org.pe", "https://student.ucsmconecta.org.pe", "https://api.ucsmconecta.org.pe")

    private fun corsFor(allowed: AllowedOrigins): CorsConfiguration {
        val source = CorsConfig(allowed).corsConfigurationSource() as UrlBasedCorsConfigurationSource
        return source.getCorsConfiguration(MockHttpServletRequest("GET", "/api/v2/me"))!!
    }

    @Test
    fun `la lista por defecto son solo los tres dominios propios`() {
        assertEquals(own, AllowedOrigins(own).patterns())
    }

    @Test
    fun `un asterisco se ignora y los espacios y vacios se limpian`() {
        val patterns = AllowedOrigins(listOf("*", " https://ucsmconecta.org.pe ", "", "https://student.ucsmconecta.org.pe", "https://api.ucsmconecta.org.pe")).patterns()
        assertEquals(own, patterns)
        assertFalse("*" in patterns)
    }

    @Test
    fun `se puede anadir un origen por configuracion`() {
        assertTrue("http://localhost:*" in AllowedOrigins(own + "http://localhost:*").patterns())
    }

    @Test
    fun `solo con asterisco no se acepta ningun origen`() {
        assertEquals(emptyList(), AllowedOrigins(listOf("*")).patterns())
    }

    @Test
    fun `CORS acepta las webs propias y rechaza cualquier otro sitio, ngrok y localhost incluidos`() {
        val cors = corsFor(AllowedOrigins(own))
        own.forEach { assertNotNull(cors.checkOrigin(it), it) }
        assertNull(cors.checkOrigin("https://evil.example"))
        assertNull(cors.checkOrigin("https://atacante.ngrok-free.app"))
        assertNull(cors.checkOrigin("https://algo.ngrok.io"))
        assertNull(cors.checkOrigin("http://localhost:3000"))
        assertNull(cors.checkOrigin("http://127.0.0.1:8080"))
        assertNull(cors.checkOrigin("http://10.0.2.2:8080"))
        assertNull(cors.checkOrigin("http://ucsmconecta.org.pe"))
        assertNull(cors.checkOrigin("https://ucsmconecta.org.pe.evil.example"))
        assertTrue(cors.allowCredentials == true)
    }

    @Test
    fun `no quedan restos de ngrok en cabeceras ni metodos innecesarios`() {
        val cors = corsFor(AllowedOrigins(own))
        assertFalse(cors.allowedHeaders!!.any { it.contains("ngrok", ignoreCase = true) })
        assertEquals(listOf("GET", "POST", "PUT", "PATCH", "DELETE"), cors.allowedMethods)
    }
}
