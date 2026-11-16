package com.ucsm.conecta.ucsmconecta.shared.security.login

import jakarta.servlet.http.HttpSession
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
    fun form(
        @RequestParam(defaultValue = "false") required: Boolean,
        session: HttpSession,
        model: Model
    ): String {
        // Cambio obligatorio (la contraseña era el DNI): se avisa y se precarga el usuario con el que intentó entrar
        model.addAttribute("required", required)
        if (required) (session.getAttribute(PENDING_USER_ATTRIBUTE) as? String)?.let { model.addAttribute("username", it) }
        return "password-change"
    }

    @PostMapping
    fun submit(
        @RequestParam(defaultValue = "") username: String,
        @RequestParam(defaultValue = "") currentPassword: String,
        @RequestParam(defaultValue = "") newPassword: String,
        @RequestParam(defaultValue = "") confirmPassword: String,
        @RequestParam(defaultValue = "false") required: Boolean,
        session: HttpSession,
        model: Model
    ): String {
        val errors = when (val result = passwordChange.change(username, currentPassword, newPassword, confirmPassword, "el login")) {
            PasswordChangeService.Result.Changed -> {
                session.removeAttribute(PENDING_USER_ATTRIBUTE)
                return "redirect:/login?changed=true"
            }
            PasswordChangeService.Result.InvalidCredentials -> listOf(PasswordChangeService.INVALID_MESSAGE)
            PasswordChangeService.Result.Locked -> listOf(PasswordChangeService.LOCKED_MESSAGE)
            is PasswordChangeService.Result.PolicyViolation -> result.errors
        }
        model.addAttribute("errors", errors)
        model.addAttribute("username", username)
        model.addAttribute("required", required)
        return "password-change"
    }

    companion object {
        const val PENDING_USER_ATTRIBUTE = "ucsm.password-change.pending-user"
    }
}
