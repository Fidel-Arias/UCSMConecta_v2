package com.ucsm.conecta.ucsmconecta.shared.security.login

import com.ucsm.conecta.ucsmconecta.audit.application.AuditLogService
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Controller
import org.springframework.transaction.annotation.Transactional
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import java.time.Instant

/**
 * Cambio de contraseña voluntario, sin haber iniciado sesión: el usuario escribe su correo (o DNI), su contraseña
 * actual y la nueva. Cuelga de la ruta /login para quedar cubierto por las mismas reglas de acceso y el mismo límite de
 * Nginx que el login. Verificar la contraseña actual cuenta como intento de login: 5 fallos seguidos bloquean 1 minuto.
 */
@Controller
@RequestMapping("/login/change-password")
class PasswordChangeController(
    private val users: UserAccountJpaRepository,
    private val passwordEncoder: PasswordEncoder,
    private val attempts: LoginAttemptService,
    private val auditLogService: AuditLogService
) {

    companion object {
        private const val INVALID = "El correo o la contraseña actual no son correctos."
        private const val LOCKED = "Demasiados intentos fallidos. Espera 1 minuto e inténtalo de nuevo."
    }

    /** Hash de relleno: así tarda lo mismo con un usuario que no existe y no se puede adivinar quién tiene cuenta. */
    private val dummyHash: String by lazy { requireNotNull(passwordEncoder.encode("relleno-sin-uso")) }

    @GetMapping
    fun form(): String = "password-change"

    @PostMapping
    @Transactional
    fun submit(
        @RequestParam(defaultValue = "") username: String,
        @RequestParam(defaultValue = "") currentPassword: String,
        @RequestParam(defaultValue = "") newPassword: String,
        @RequestParam(defaultValue = "") confirmPassword: String,
        model: Model
    ): String {
        fun fail(vararg errors: String): String {
            model.addAttribute("errors", errors.toList())
            model.addAttribute("username", username)
            return "password-change"
        }

        val user = username.trim().takeIf { it.isNotEmpty() }?.let { users.findByIdentifier(it) }
        val usable = user != null && user.isActive && user.person.isActive

        if (usable && user.lockedUntil?.isAfter(Instant.now()) == true) return fail(LOCKED)

        val currentOk = passwordEncoder.matches(currentPassword, if (usable) user.passwordHash else dummyHash)
        if (!usable || !currentOk) {
            return if (usable && attempts.recordFailure(username)) fail(LOCKED) else fail(INVALID)
        }

        val errors = PasswordPolicy.validate(newPassword, confirmPassword, user.person.documentNumber, user.person.email).toMutableList()
        if (newPassword == currentPassword && newPassword.isNotBlank()) errors += "La contraseña nueva debe ser distinta de la actual."
        if (errors.isNotEmpty()) return fail(*errors.toTypedArray())

        user.passwordHash = requireNotNull(passwordEncoder.encode(newPassword))
        user.failedLoginAttempts = 0
        user.lockedUntil = null
        users.save(user)
        auditLogService.logEvent(
            action = "PASSWORD_CHANGED_BY_USER",
            entityType = "UserAccount",
            entityId = user.id,
            newValues = "{\"motivo\": \"Cambio de contraseña desde el login\"}",
            userId = user.id
        )
        return "redirect:/login?changed=true"
    }
}
