package com.ucsm.conecta.ucsmconecta.shared.security.login

import org.springframework.mock.web.MockFilterChain
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LoginIdentifierTest {

    @Test
    fun `el correo se normaliza a minusculas y sin espacios`() {
        assertEquals("ana@ucsm.edu.pe", LoginIdentifier.normalize("  Ana@UCSM.edu.pe ", "email"))
    }

    @Test
    fun `un correo mal formado o un DNI en la pestana de correo se rechaza`() {
        assertNull(LoginIdentifier.normalize("12345678", "email"))
        assertNull(LoginIdentifier.normalize("ana@", "email"))
        assertNull(LoginIdentifier.normalize("", "email"))
    }

    @Test
    fun `el DNI acepta solo letras y numeros de 6 a 15 y se rechaza un correo`() {
        assertEquals("12345678", LoginIdentifier.normalize(" 12345678 ", "dni"))
        assertEquals("CE123456", LoginIdentifier.normalize("CE123456", "dni"))
        assertNull(LoginIdentifier.normalize("ana@ucsm.edu.pe", "dni"))
        assertNull(LoginIdentifier.normalize("123", "dni"))
        assertNull(LoginIdentifier.normalize("1234567890123456", "dni"))
    }

    @Test
    fun `sin tipo se comporta como antes`() {
        assertEquals("cualquier cosa", LoginIdentifier.normalize(" cualquier cosa ", null))
        assertEquals("", LoginIdentifier.normalize(null, null))
    }

    @Test
    fun `el filtro pasa el usuario normalizado a la autenticacion`() {
        val request = MockHttpServletRequest("POST", "/login").apply {
            servletPath = "/login"; setParameter("loginType", "email"); setParameter("username", " ANA@ucsm.edu.pe ")
        }
        val chain = MockFilterChain()
        LoginIdentifierFilter().doFilter(request, MockHttpServletResponse(), chain)
        assertEquals("ana@ucsm.edu.pe", chain.request!!.getParameter("username"))
        assertEquals("ana@ucsm.edu.pe", chain.request!!.parameterMap["username"]!!.single())
    }

    @Test
    fun `el filtro rechaza un formato que no corresponde al tipo y conserva la pestana`() {
        val request = MockHttpServletRequest("POST", "/login").apply {
            servletPath = "/login"; setParameter("loginType", "dni"); setParameter("username", "ana@ucsm.edu.pe")
        }
        val response = MockHttpServletResponse()
        val chain = MockFilterChain()
        LoginIdentifierFilter().doFilter(request, response, chain)
        assertEquals("/login?error=true&type=dni", response.redirectedUrl)
        assertNull(chain.request)
    }

    @Test
    fun `el filtro no toca otras rutas ni clientes sin tipo`() {
        val other = MockHttpServletRequest("POST", "/api/x").apply { servletPath = "/api/x" }
        val chain1 = MockFilterChain()
        LoginIdentifierFilter().doFilter(other, MockHttpServletResponse(), chain1)
        assertTrue(chain1.request === other)

        val legacy = MockHttpServletRequest("POST", "/login").apply { servletPath = "/login"; setParameter("username", "12345678") }
        val chain2 = MockFilterChain()
        LoginIdentifierFilter().doFilter(legacy, MockHttpServletResponse(), chain2)
        assertEquals("12345678", chain2.request!!.getParameter("username"))
    }
}
