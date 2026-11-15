package com.ucsm.conecta.ucsmconecta.shared.security.login

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletRequestWrapper
import jakarta.servlet.http.HttpServletResponse
import org.springframework.web.filter.OncePerRequestFilter

/**
 * El login ofrece dos formas de ingresar: por correo o por DNI. La página manda el tipo elegido en `loginType`.
 * Los clientes que no lo mandan (panel, portal) siguen funcionando igual que antes.
 */
object LoginIdentifier {

    private val EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    // DNI (8 dígitos) o carné de extranjería / pasaporte (alfanumérico, hasta 15)
    private val DOCUMENT = Regex("^[A-Za-z0-9]{6,15}$")

    fun safeType(type: String?): String? = type?.takeIf { it == "email" || it == "dni" }

    /** Devuelve el identificador normalizado, o null si no tiene el formato del tipo elegido. */
    fun normalize(raw: String?, type: String?): String? {
        val value = raw?.trim().orEmpty()
        return when (type) {
            "email" -> value.lowercase().takeIf { it.length <= 254 && EMAIL.matches(it) }
            "dni" -> value.takeIf { DOCUMENT.matches(it) }
            else -> value
        }
    }
}

/**
 * Valida y normaliza el usuario antes de autenticar: el correo va en minúsculas y sin espacios, el DNI sin espacios.
 * Un formato que no corresponde al tipo elegido se rechaza con el mismo mensaje genérico, sin contar como intento fallido.
 */
class LoginIdentifierFilter : OncePerRequestFilter() {

    override fun shouldNotFilter(request: HttpServletRequest): Boolean =
        !(request.method == "POST" && request.servletPath == "/login")

    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain) {
        val type = request.getParameter("loginType")
        val id = LoginIdentifier.normalize(request.getParameter("username"), type)
        if (id == null) {
            response.sendRedirect("${request.contextPath}/login?error=true&type=${LoginIdentifier.safeType(type)}")
            return
        }
        chain.doFilter(object : HttpServletRequestWrapper(request) {
            override fun getParameter(name: String): String? = if (name == "username") id else super.getParameter(name)
            override fun getParameterValues(name: String): Array<String>? =
                if (name == "username") arrayOf(id) else super.getParameterValues(name)
            override fun getParameterMap(): Map<String, Array<String>> =
                super.getParameterMap() + ("username" to arrayOf(id))
        }, response)
    }
}
