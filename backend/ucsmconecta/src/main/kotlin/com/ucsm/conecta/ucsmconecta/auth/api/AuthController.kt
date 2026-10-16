package com.ucsm.conecta.ucsmconecta.auth.api

import com.ucsm.conecta.ucsmconecta.auth.api.dto.CurrentUserResponse
import com.ucsm.conecta.ucsmconecta.auth.application.CurrentUserService
import jakarta.servlet.http.HttpServletRequest
import org.springframework.security.core.Authentication
import org.springframework.security.web.csrf.CsrfToken
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v2/auth")
class AuthController(
    private val currentUserService: CurrentUserService
) {

    @GetMapping("/csrf")
    fun csrf(
        request: HttpServletRequest
    ): Map<String, String> {

        val token =
            request.getAttribute(
                CsrfToken::class.java.name
            ) as CsrfToken

        return mapOf(
            "token" to token.token
        )
    }

    @GetMapping("/me")
    fun me(
        authentication: Authentication
    ): CurrentUserResponse {

        return currentUserService
            .getCurrentUser(authentication)
    }
}