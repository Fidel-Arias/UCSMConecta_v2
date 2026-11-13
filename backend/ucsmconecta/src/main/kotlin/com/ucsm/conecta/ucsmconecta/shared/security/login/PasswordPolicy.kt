package com.ucsm.conecta.ucsmconecta.shared.security.login

/** Reglas de la contraseña nueva: 8 caracteres como mínimo y que no sea el DNI ni el correo. */
object PasswordPolicy {

    const val MIN_LENGTH = 8

    /** BCrypt ignora todo lo que pase de 72 bytes. */
    const val MAX_BYTES = 72

    /** Devuelve los mensajes de error (vacío si la contraseña es válida). */
    fun validate(newPassword: String, confirmation: String, documentNumber: String, email: String?): List<String> {
        val errors = mutableListOf<String>()
        if (newPassword.isBlank()) {
            errors += "Escribe la nueva contraseña."
            return errors
        }
        if (newPassword.length < MIN_LENGTH) errors += "La contraseña debe tener al menos $MIN_LENGTH caracteres."
        if (newPassword.toByteArray(Charsets.UTF_8).size > MAX_BYTES) errors += "La contraseña es demasiado larga (máximo $MAX_BYTES caracteres)."
        if (newPassword.trim().equals(documentNumber.trim(), ignoreCase = true)) errors += "La contraseña no puede ser tu número de DNI."
        if (!email.isNullOrBlank() && newPassword.trim().equals(email.trim(), ignoreCase = true)) errors += "La contraseña no puede ser tu correo electrónico."
        if (newPassword != confirmation) errors += "Las contraseñas no coinciden."
        return errors
    }
}
