package com.ucsm.conecta.ucsmconecta.shared.security.login

import com.ucsm.conecta.ucsmconecta.audit.application.AuditLogService
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import jakarta.servlet.http.HttpSession
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Controller
import org.springframework.transaction.annotation.Transactional
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import java.util.UUID

/**
 * Página de "cambia tu contraseña" que se muestra al iniciar sesión con el DNI como contraseña.
 * No hay usuario autenticado: solo se entra si el servidor ya comprobó la contraseña (clave en la sesión).
 * Al terminar vuelve al login para entrar con la contraseña nueva; la petición OAuth guardada se conserva.
 */
@Controller
@RequestMapping("/password/change")
class PasswordChangeController(
    private val users: UserAccountJpaRepository,
    private val passwordEncoder: PasswordEncoder,
    private val auditLogService: AuditLogService
) {

    companion object {
        const val SESSION_KEY = "PASSWORD_CHANGE_USER_CODE"
    }

    @GetMapping
    fun form(session: HttpSession): String =
        if (session.getAttribute(SESSION_KEY) is UUID) "password-change" else "redirect:/login"

    @PostMapping
    @Transactional
    fun submit(
        @RequestParam(defaultValue = "") newPassword: String,
        @RequestParam(defaultValue = "") confirmPassword: String,
        session: HttpSession,
        model: Model
    ): String {
        val userCode = session.getAttribute(SESSION_KEY) as? UUID ?: return "redirect:/login"
        val user = users.findByCodeWithPerson(userCode)
        if (user == null || !user.isActive || !user.person.isActive) {
            session.removeAttribute(SESSION_KEY)
            return "redirect:/login"
        }

        val errors = PasswordPolicy.validate(newPassword, confirmPassword, user.person.documentNumber, user.person.email)
        if (errors.isNotEmpty()) {
            model.addAttribute("errors", errors)
            return "password-change"
        }

        user.passwordHash = requireNotNull(passwordEncoder.encode(newPassword))
        user.failedLoginAttempts = 0
        user.lockedUntil = null
        users.save(user)
        auditLogService.logEvent(
            action = "PASSWORD_CHANGED_ON_LOGIN",
            entityType = "UserAccount",
            entityId = user.id,
            newValues = "{\"motivo\": \"Cambio obligatorio: la contraseña era el DNI\"}",
            userId = user.id
        )
        session.removeAttribute(SESSION_KEY)
        return "redirect:/login?changed=true"
    }
}
