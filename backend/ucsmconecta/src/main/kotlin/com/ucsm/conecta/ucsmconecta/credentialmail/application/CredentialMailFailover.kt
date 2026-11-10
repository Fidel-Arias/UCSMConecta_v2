package com.ucsm.conecta.ucsmconecta.credentialmail.application

import jakarta.mail.AuthenticationFailedException
import jakarta.mail.SendFailedException
import org.springframework.mail.MailAuthenticationException
import java.io.IOException

/** Si un proveedor falla por sí mismo (claves, IP, red, cuota), el correo se reintenta con el siguiente. */
object CredentialMailFailover {

    private val providerErrorNames = setOf("SMTPSenderFailedException", "MailConnectException")
    private val quotaWords = listOf("quota", "limit", "exceed")

    /** `true` si el error es del proveedor y no del destinatario (un correo inexistente no mejora con otro proveedor). */
    fun isProviderFailure(error: Throwable): Boolean {
        val chain = generateSequence(error) { it.cause }.take(8).toList()

        if (chain.any { it is SendFailedException && !it.invalidAddresses.isNullOrEmpty() }) return false

        return chain.any {
            it is AuthenticationFailedException ||
                it is MailAuthenticationException ||
                it is IOException ||
                it.javaClass.simpleName in providerErrorNames ||
                quotaWords.any { word -> it.message?.lowercase()?.contains(word) == true }
        }
    }

    /**
     * Prueba primero [first] y, si falla por culpa del proveedor, los demás de [available] en orden.
     * @return el proveedor con el que salió el correo.
     */
    fun send(first: String, available: List<String>, attempt: (String) -> Unit): String {
        var firstError: Exception? = null
        for (provider in listOf(first) + available.filter { it != first }) {
            try {
                attempt(provider)
                return provider
            } catch (e: Exception) {
                if (firstError == null) firstError = e
                if (!isProviderFailure(e)) throw e
            }
        }
        throw firstError ?: IllegalStateException("No hay proveedores de correo disponibles")
    }
}
