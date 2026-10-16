package com.ucsm.conecta.ucsmconecta.shared.security.handler

import com.fasterxml.jackson.databind.ObjectMapper
import com.ucsm.conecta.ucsmconecta.shared.api.ApiError
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.security.core.AuthenticationException
import org.springframework.security.web.AuthenticationEntryPoint
import org.springframework.stereotype.Component

@Component
class RestAuthenticationEntryPoint(
    private val objectMapper: ObjectMapper
) : AuthenticationEntryPoint {

    override fun commence(
        request: HttpServletRequest,
        response: HttpServletResponse,
        authException: AuthenticationException
    ) {

        response.status =
            HttpStatus.UNAUTHORIZED.value()

        response.contentType =
            "application/json"

        response.characterEncoding =
            "UTF-8"

        val body =
            ApiError(
                status =
                    HttpStatus.UNAUTHORIZED.value(),

                error =
                    HttpStatus.UNAUTHORIZED
                        .reasonPhrase,

                code =
                    "UNAUTHENTICATED",

                message =
                    "Autenticación requerida",

                path =
                    request.requestURI
            )

        objectMapper.writeValue(
            response.outputStream,
            body
        )
    }
}