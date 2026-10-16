package com.ucsm.conecta.ucsmconecta.shared.security.handler

import com.fasterxml.jackson.databind.ObjectMapper
import com.ucsm.conecta.ucsmconecta.shared.api.ApiError
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.web.access.AccessDeniedHandler
import org.springframework.stereotype.Component

@Component
class RestAccessDeniedHandler(
    private val objectMapper: ObjectMapper
) : AccessDeniedHandler {

    override fun handle(
        request: HttpServletRequest,
        response: HttpServletResponse,
        accessDeniedException:
        AccessDeniedException
    ) {

        response.status =
            HttpStatus.FORBIDDEN.value()

        response.contentType =
            "application/json"

        response.characterEncoding =
            "UTF-8"

        val body =
            ApiError(
                status =
                    HttpStatus.FORBIDDEN.value(),

                error =
                    HttpStatus.FORBIDDEN
                        .reasonPhrase,

                code =
                    "ACCESS_DENIED",

                message =
                    "No tiene permisos para realizar esta operación",

                path =
                    request.requestURI
            )

        objectMapper.writeValue(
            response.outputStream,
            body
        )
    }
}