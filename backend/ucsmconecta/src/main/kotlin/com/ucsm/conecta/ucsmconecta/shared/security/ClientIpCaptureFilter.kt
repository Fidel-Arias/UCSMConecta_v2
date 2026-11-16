package com.ucsm.conecta.ucsmconecta.shared.security

import com.ucsm.conecta.ucsmconecta.shared.util.ClientIpResolver
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.boot.web.servlet.FilterRegistrationBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.Ordered
import org.springframework.web.filter.OncePerRequestFilter

/**
 * Guarda las cabeceras de IP tal como llegan, ANTES del ForwardedHeaderFilter de Spring (forward-headers-strategy: framework),
 * que las oculta y cambia request.remoteAddr por el primer valor de X-Forwarded-For, el que controla el cliente.
 */
class ClientIpCaptureFilter : OncePerRequestFilter() {

    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain) {
        request.setAttribute(ClientIpResolver.ATTR_FORWARDED_FOR, request.getHeader("X-Forwarded-For"))
        request.setAttribute(ClientIpResolver.ATTR_REAL_IP, request.getHeader("X-Real-IP"))
        request.setAttribute(ClientIpResolver.ATTR_PEER, request.remoteAddr)
        chain.doFilter(request, response)
    }
}

@Configuration
class ClientIpConfig {

    @Bean
    fun clientIpCaptureFilter(): FilterRegistrationBean<ClientIpCaptureFilter> =
        FilterRegistrationBean(ClientIpCaptureFilter()).apply {
            order = Ordered.HIGHEST_PRECEDENCE
            addUrlPatterns("/*")
        }
}
