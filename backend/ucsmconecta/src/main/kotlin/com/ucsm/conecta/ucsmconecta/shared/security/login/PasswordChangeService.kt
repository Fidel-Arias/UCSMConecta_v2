package com.ucsm.conecta.ucsmconecta.shared.security.login

import com.ucsm.conecta.ucsmconecta.audit.application.AuditLogService
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

/**
 * Cambio de contraseña voluntario sin haber iniciado sesión: se comprueba la contraseña actual, se aplican las reglas
 * de [PasswordPolicy] y se guarda la nueva. Lo usan la página del login (Thymeleaf) y la web de participantes (JSON).
 * Verificar la contraseña actual cuenta como intento de login: 5 fallos seguidos bloquean la cuenta 1 minuto.
 */
@Service
class PasswordChangeService(
    private val users: UserAccountJpaRepository,
    private val passwordEncoder: PasswordEncoder,
    private val attempts: LoginAttemptService,
    private val auditLogService: AuditLogService
) {

    sealed interface Result {
        data object Changed : Result
        /** Usuario inexistente, cuenta desactivada o contraseña actual mala: el mismo resultado para no revelar quién tiene cuenta. */
        data object InvalidCredentials : Result
        data object Locked : Result
        data class PolicyViolation(val errors: List<String>) : Result
    }

    companion object {
        const val INVALID_MESSAGE = "El correo o la contraseña actual no son correctos."
        const val LOCKED_MESSAGE = "Demasiados intentos fallidos. Espera 1 minuto e inténtalo de nuevo."
    }

    /** Hash de relleno: así tarda lo mismo con un usuario que no existe y no se puede adivinar quién tiene cuenta. */
    private val dummyHash: String by lazy { requireNotNull(passwordEncoder.encode("relleno-sin-uso")) }

    @Transactional
    fun change(username: String, currentPassword: String, newPassword: String, confirmPassword: String, origin: String): Result {
        val user = username.trim().takeIf { it.isNotEmpty() }?.let { users.findByIdentifier(it) }
        val usable = user != null && user.isActive && user.person.isActive

        if (usable && user.lockedUntil?.isAfter(Instant.now()) == true) return Result.Locked

        val currentOk = passwordEncoder.matches(currentPassword, if (usable) user.passwordHash else dummyHash)
        if (!usable || !currentOk) {
            return if (usable && attempts.recordFailure(username)) Result.Locked else Result.InvalidCredentials
        }

        val errors = PasswordPolicy.validate(newPassword, confirmPassword, user.person.documentNumber, user.person.email).toMutableList()
        if (newPassword == currentPassword && newPassword.isNotBlank()) errors += "La contraseña nueva debe ser distinta de la actual."
        if (errors.isNotEmpty()) return Result.PolicyViolation(errors)

        user.passwordHash = requireNotNull(passwordEncoder.encode(newPassword))
        user.failedLoginAttempts = 0
        user.lockedUntil = null
        users.save(user)
        auditLogService.logEvent(
            action = "PASSWORD_CHANGED_BY_USER",
            entityType = "UserAccount",
            entityId = user.id,
            newValues = "{\"motivo\": \"Cambio de contraseña desde $origin\"}",
            userId = user.id
        )
        return Result.Changed
    }
}
