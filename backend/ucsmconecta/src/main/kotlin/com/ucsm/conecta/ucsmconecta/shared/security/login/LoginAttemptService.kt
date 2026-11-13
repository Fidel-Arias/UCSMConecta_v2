package com.ucsm.conecta.ucsmconecta.shared.security.login

import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant
import java.util.UUID

/** Cuenta los intentos fallidos de inicio de sesión: al 5.º seguido, la cuenta se bloquea 1 minuto. */
@Service
class LoginAttemptService(
    private val users: UserAccountJpaRepository
) {

    companion object {
        const val MAX_ATTEMPTS = 5
        val LOCK_DURATION: Duration = Duration.ofMinutes(1)
    }

    /** Registra un fallo de contraseña. Devuelve true si la cuenta quedó bloqueada. Si el usuario no existe no hace nada. */
    @Transactional
    fun recordFailure(identifier: String?): Boolean {
        val now = Instant.now()
        val user = identifier?.trim()?.takeIf { it.isNotEmpty() }?.let { users.findByIdentifier(it) } ?: return false
        val id = requireNotNull(user.id)
        users.registerFailedLogin(id, MAX_ATTEMPTS, now.plus(LOCK_DURATION))
        return users.findLockedUntil(id)?.isAfter(now) == true
    }

    /** Un inicio de sesión correcto reinicia el contador. */
    @Transactional
    fun recordSuccess(userCode: UUID) {
        users.clearFailedLogins(userCode)
    }
}
