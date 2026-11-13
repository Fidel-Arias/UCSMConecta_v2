package com.ucsm.conecta.ucsmconecta.shared.security.login

import com.ucsm.conecta.ucsmconecta.shared.security.CustomUserDetails
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.beans.factory.annotation.Value
import org.springframework.security.core.Authentication
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler
import org.springframework.stereotype.Component

/** Igual que antes (continúa la petición OAuth guardada) y además reinicia el contador de intentos fallidos. */
@Component
class LoginSuccessHandler(
    private val attempts: LoginAttemptService,
    @Value("\${app.frontend-url:http://localhost:3000/dashboard}") defaultFrontendSuccessUrl: String
) : SavedRequestAwareAuthenticationSuccessHandler() {

    init {
        setDefaultTargetUrl(defaultFrontendSuccessUrl)
    }

    override fun onAuthenticationSuccess(request: HttpServletRequest, response: HttpServletResponse, authentication: Authentication) {
        (authentication.principal as? CustomUserDetails)?.let { attempts.recordSuccess(it.userCode) }
        super.onAuthenticationSuccess(request, response, authentication)
    }
}
