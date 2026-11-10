package com.ucsm.conecta.ucsmconecta.credentialmail.config

import org.springframework.boot.context.properties.ConfigurationProperties

/** Un proveedor de correo por SMTP con su cuota diaria (planes gratuitos). */
data class MailProviderProperties(
    val key: String,
    val name: String,
    val host: String,
    val port: Int = 587,
    val username: String = "",
    val password: String = "",
    val dailyLimit: Int = 0,
    val enabled: Boolean = false
) {
    /** Solo se usa si está activo, tiene servidor, credenciales y una cuota mayor a cero. */
    val usable: Boolean
        get() = enabled && host.isNotBlank() && username.isNotBlank() && password.isNotBlank() && dailyLimit > 0
}

@ConfigurationProperties(prefix = "app.mail")
data class MailProperties(
    val from: String = "info@ucsmconecta.org.pe",
    val fromName: String = "UCSMConecta",
    val replyTo: String = "",
    val eventDate: String = "",
    val eventPlace: String = "",
    val apkUrl: String = "",
    val iosUrl: String = "",
    val videoUrl: String = "",
    val contactEmail: String = "",
    val facebookUrl: String = "",
    val instagramUrl: String = "",
    val websiteUrl: String = "",
    val providers: List<MailProviderProperties> = emptyList()
)
