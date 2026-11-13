package com.ucsm.conecta.ucsmconecta.shared.security.login

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.BadCredentialsException
import org.springframework.security.authentication.LockedException
import org.springframework.security.core.AuthenticationException
import org.springframework.security.web.DefaultRedirectStrategy
import org.springframework.security.web.authentication.AuthenticationFailureHandler
import org.springframework.stereotype.Component

/** Decide a dónde va el usuario cuando el inicio de sesión no se completa. */
@Component
class LoginFailureHandler(
    private val attempts: LoginAttemptService
) : AuthenticationFailureHandler {

    private val redirect = DefaultRedirectStrategy()

    override fun onAuthenticationFailure(request: HttpServletRequest, response: HttpServletResponse, exception: AuthenticationException) {
        val target = when (exception) {
            is LockedException -> "/login?locked=true"
            is BadCredentialsException ->
                if (attempts.recordFailure(request.getParameter("username"))) "/login?locked=true" else "/login?error=true"
            else -> "/login?error=true"
        }
        redirect.sendRedirect(request, response, target)
    }
}
