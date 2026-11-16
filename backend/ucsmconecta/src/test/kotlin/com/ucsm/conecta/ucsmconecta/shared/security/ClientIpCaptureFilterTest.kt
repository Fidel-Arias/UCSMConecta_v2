package com.ucsm.conecta.ucsmconecta.shared.security

import com.ucsm.conecta.ucsmconecta.shared.util.ClientIpResolver
import org.springframework.mock.web.MockFilterChain
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import kotlin.test.Test
import kotlin.test.assertEquals

class ClientIpCaptureFilterTest {

    @Test
    fun `guarda las cabeceras y la direccion de la conexion tal como llegan`() {
        val request = MockHttpServletRequest("DELETE", "/api/x").apply {
            remoteAddr = "172.18.0.5"
            addHeader("X-Forwarded-For", "8.8.8.8, 190.12.34.56")
            addHeader("X-Real-IP", "190.12.34.56")
        }
        ClientIpCaptureFilter().doFilter(request, MockHttpServletResponse(), MockFilterChain())
        assertEquals("8.8.8.8, 190.12.34.56", request.getAttribute(ClientIpResolver.ATTR_FORWARDED_FOR))
        assertEquals("190.12.34.56", request.getAttribute(ClientIpResolver.ATTR_REAL_IP))
        assertEquals("172.18.0.5", request.getAttribute(ClientIpResolver.ATTR_PEER))
    }

    @Test
    fun `el resolvedor usa lo guardado aunque Spring luego oculte las cabeceras y cambie la direccion remota`() {
        val request = MockHttpServletRequest().apply {
            remoteAddr = "172.18.0.5"
            addHeader("X-Forwarded-For", "8.8.8.8, 203.0.113.9")
        }
        ClientIpCaptureFilter().doFilter(request, MockHttpServletResponse(), MockFilterChain())
        // lo que hace el ForwardedHeaderFilter de Spring: la dirección remota pasa a ser el PRIMER valor (el del cliente)
        request.remoteAddr = "8.8.8.8"
        val client = ClientIpResolver.resolve(request)
        assertEquals("203.0.113.9", client.address)
        assertEquals("x-forwarded-for", client.source)
    }
}
