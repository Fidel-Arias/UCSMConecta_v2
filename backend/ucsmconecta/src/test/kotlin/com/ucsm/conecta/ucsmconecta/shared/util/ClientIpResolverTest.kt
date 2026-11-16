package com.ucsm.conecta.ucsmconecta.shared.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ClientIpResolverTest {

    private fun ip(xff: String? = null, real: String? = null, remote: String? = "172.18.0.5") =
        ClientIpResolver.resolve(xff, real, remote)

    @Test
    fun `una sola IP en X-Forwarded-For es la del cliente`() {
        val r = ip(xff = "190.12.34.56")
        assertEquals("190.12.34.56", r.address)
        assertEquals("x-forwarded-for", r.source)
        assertTrue(r.isPublic)
    }

    @Test
    fun `un cliente que escribe su propia X-Forwarded-For no puede hacerse pasar por otra IP`() {
        // Nginx agrega al final la IP real (190.12.34.56); lo de la izquierda lo escribió el cliente
        assertEquals("190.12.34.56", ip(xff = "8.8.8.8, 190.12.34.56").address)
        assertEquals("190.12.34.56", ip(xff = "1.1.1.1, 8.8.8.8, 190.12.34.56").address)
    }

    @Test
    fun `se saltan los saltos privados de nuestros proxies (Docker, loopback)`() {
        assertEquals("190.12.34.56", ip(xff = "190.12.34.56, 172.18.0.2, 127.0.0.1").address)
        assertEquals("190.12.34.56", ip(xff = "190.12.34.56, 10.0.0.7, 192.168.1.4").address)
    }

    @Test
    fun `X-Real-IP, que Nginx sobrescribe, tiene prioridad sobre X-Forwarded-For`() {
        val r = ip(xff = "8.8.8.8, 1.2.3.4", real = "190.12.34.56")
        assertEquals("190.12.34.56", r.address)
        assertEquals("x-real-ip", r.source)
        assertEquals("8.8.8.8, 1.2.3.4", r.forwardedFor) // se conserva la cabecera cruda para investigar
    }

    @Test
    fun `sin X-Forwarded-For usa X-Real-IP y por ultimo la direccion remota`() {
        assertEquals("x-real-ip", ip(real = "190.12.34.56").source)
        val remoto = ip(remote = "172.18.0.5")
        assertEquals("172.18.0.5", remoto.address)
        assertEquals("remote-addr", remoto.source)
        assertFalse(remoto.isPublic) // diagnóstico: el proxy no está enviando la IP real
    }

    @Test
    fun `los valores que no son una IP numerica se ignoran (nunca se resuelve un nombre)`() {
        assertEquals("190.12.34.56", ip(xff = "190.12.34.56, google.com, <script>, 999.1.1.1, 1.2.3").address)
        assertNull(ClientIpResolver.resolve("evil.com", "otro.com", "tampoco.com").address)
        assertFalse(ClientIpResolver.isLiteral("localhost"))
        assertFalse(ClientIpResolver.isLiteral("1.2.3.4.5"))
        assertFalse(ClientIpResolver.isLiteral(""))
    }

    @Test
    fun `reconoce IPv6 y las privadas`() {
        assertEquals("2800:200:e000:1:0:0:0:1", ip(xff = "2800:200:e000:1::1").address) // Java la entrega expandida; inet de PostgreSQL la acepta igual
        assertTrue(ClientIpResolver.isPrivate("fd00::1"))
        assertTrue(ClientIpResolver.isPrivate("::1"))
        assertTrue(ClientIpResolver.isPrivate("169.254.1.1"))
        assertFalse(ClientIpResolver.isPrivate("2800:200:e000:1::1"))
        assertEquals("190.12.34.56", ip(xff = "::ffff:190.12.34.56").address) // IPv4 mapeada
    }

    @Test
    fun `el user agent se recorta y vacio es nulo`() {
        assertEquals(500, ClientIpResolver.resolve("1.2.3.4", null, null, "x".repeat(900)).userAgent?.length)
        assertNull(ClientIpResolver.resolve("1.2.3.4", null, null, "  ").userAgent)
    }
}
