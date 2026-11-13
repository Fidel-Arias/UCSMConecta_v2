package com.ucsm.conecta.ucsmconecta.shared.security.login

import org.springframework.security.authentication.CredentialsExpiredException
import java.util.UUID

/** La contraseña escrita es correcta pero es el DNI: hay que cambiarla antes de entrar. */
class PasswordChangeRequiredException(val userCode: UUID) :
    CredentialsExpiredException("Debes cambiar tu contraseña")
