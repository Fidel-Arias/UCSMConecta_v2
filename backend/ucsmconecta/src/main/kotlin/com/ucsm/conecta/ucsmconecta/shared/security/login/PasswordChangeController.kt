package com.ucsm.conecta.ucsmconecta.shared.security.login

import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam

/**
 * Página de cambio de contraseña del login (la usan las apps móviles y el panel por el flujo OAuth).
 * Cuelga de la ruta /login para quedar cubierta por las mismas reglas de acceso y el mismo límite de Nginx que el login.
 */
@Controller
@RequestMapping("/login/change-password")
class PasswordChangeController(
    private val passwordChange: PasswordChangeService
) {

    @GetMapping
    fun form(): String = "password-change"

    @PostMapping
    fun submit(
        @RequestParam(defaultValue = "") username: String,
        @RequestParam(defaultValue = "") currentPassword: String,
        @RequestParam(defaultValue = "") newPassword: String,
        @RequestParam(defaultValue = "") confirmPassword: String,
        model: Model
    ): String {
        val errors = when (val result = passwordChange.change(username, currentPassword, newPassword, confirmPassword, "el login")) {
            PasswordChangeService.Result.Changed -> return "redirect:/login?changed=true"
            PasswordChangeService.Result.InvalidCredentials -> listOf(PasswordChangeService.INVALID_MESSAGE)
            PasswordChangeService.Result.Locked -> listOf(PasswordChangeService.LOCKED_MESSAGE)
            is PasswordChangeService.Result.PolicyViolation -> result.errors
        }
        model.addAttribute("errors", errors)
        model.addAttribute("username", username)
        return "password-change"
    }
}
