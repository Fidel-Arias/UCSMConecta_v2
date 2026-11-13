package com.ucsm.conecta.ucsmconecta.shared.security.login

import com.ucsm.conecta.ucsmconecta.shared.api.ApiError
import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

data class ChangePasswordRequest(
    val username: String = "",
    val currentPassword: String = "",
    val newPassword: String = "",
    val confirmPassword: String = ""
)

/**
 * Lo mismo que la página /login/change-password pero en JSON, para la web de participantes.
 * Es pública (no hay sesión: la identidad se prueba con la contraseña actual) y no usa 401 para las credenciales malas,
 * porque la web interpreta cualquier 401 como "sesión expirada".
 */
@RestController
@RequestMapping("/api/v2/auth/change-password")
class PasswordChangeApiController(
    private val passwordChange: PasswordChangeService
) {

    @PostMapping
    fun change(@RequestBody body: ChangePasswordRequest, request: HttpServletRequest): ResponseEntity<Any> =
        when (val result = passwordChange.change(body.username, body.currentPassword, body.newPassword, body.confirmPassword, "el portal web")) {
            PasswordChangeService.Result.Changed -> ResponseEntity.noContent().build()
            PasswordChangeService.Result.InvalidCredentials ->
                error(HttpStatus.BAD_REQUEST, "INVALID_CURRENT_PASSWORD", PasswordChangeService.INVALID_MESSAGE, request)
            PasswordChangeService.Result.Locked ->
                error(HttpStatus.TOO_MANY_REQUESTS, "ACCOUNT_LOCKED", PasswordChangeService.LOCKED_MESSAGE, request)
            is PasswordChangeService.Result.PolicyViolation ->
                error(HttpStatus.BAD_REQUEST, "PASSWORD_POLICY_VIOLATION", result.errors.joinToString(" "), request)
        }

    private fun error(status: HttpStatus, code: String, message: String, request: HttpServletRequest): ResponseEntity<Any> =
        ResponseEntity.status(status).body(
            ApiError(status = status.value(), error = status.reasonPhrase, code = code, message = message, path = request.requestURI)
        )
}
