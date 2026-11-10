package com.ucsm.conecta.ucsmconecta.credentialmail.application

import com.ucsm.conecta.ucsmconecta.credentialmail.config.MailProperties
import org.springframework.stereotype.Component
import org.thymeleaf.TemplateEngine
import org.thymeleaf.context.Context

class RenderedMail(val subject: String, val html: String, val text: String)

/** Arma el correo de credenciales a partir de la plantilla `templates/mail/credentials.html`. */
@Component
class CredentialMailRenderer(
    private val templateEngine: TemplateEngine,
    private val props: MailProperties
) {

    fun render(names: String, email: String, hasQr: Boolean = false): RenderedMail {
        val greetingName = titleCase(names)
        val ctx = Context().apply {
            setVariable("name", greetingName)
            setVariable("email", email)
            setVariable("hasQr", hasQr)
            setVariable("eventDate", props.eventDate.trim())
            setVariable("eventPlace", props.eventPlace.trim())
            setVariable("apkUrl", props.apkUrl.trim())
            setVariable("iosUrl", props.iosUrl.trim())
            setVariable("iosLabel", props.iosUrl.trim().removePrefix("https://").removePrefix("http://").trimEnd('/'))
            setVariable("videoUrl", props.videoUrl.trim())
            setVariable("contactEmail", props.contactEmail.trim())
            setVariable("facebookUrl", props.facebookUrl.trim())
            setVariable("instagramUrl", props.instagramUrl.trim())
            setVariable("websiteUrl", props.websiteUrl.trim())
        }
        return RenderedMail(
            subject = SUBJECT,
            html = templateEngine.process("mail/credentials", ctx),
            text = plainText(greetingName, email, hasQr)
        )
    }

    private fun plainText(name: String, email: String, hasQr: Boolean): String = buildString {
        appendLine("¡Hola, $name!")
        appendLine()
        appendLine("Te damos la bienvenida a la XXXIII Jornada Internacional de Ingeniería de Sistemas.")
        if (props.eventDate.isNotBlank() || props.eventPlace.isNotBlank()) {
            appendLine(listOf(props.eventDate.trim(), props.eventPlace.trim()).filter { it.isNotEmpty() }.joinToString(" - "))
        }
        appendLine()
        appendLine("Tus datos de acceso a la app:")
        appendLine("Usuario: $email")
        appendLine("Contraseña: tu número de DNI")
        if (hasQr) appendLine("Tu código QR de acceso va adjunto a este correo (también está en la sección Perfil de la app).")
        if (props.apkUrl.isNotBlank()) {
            appendLine()
            appendLine("Descarga la app (Android): ${props.apkUrl.trim()}")
        }
        if (props.iosUrl.isNotBlank()) appendLine("Si eres iOS puedes ingresar a este link: ${props.iosUrl.trim()}")
        if (props.videoUrl.isNotBlank()) appendLine("Video de uso: ${props.videoUrl.trim()}")
        appendLine()
        appendLine("Si ya pagaste tu inscripción, tu acceso está asegurado.")
        appendLine("Si aún no pagaste, realiza el pago y presenta tu boleta en la puerta de ingreso el día del evento.")
        appendLine()
        appendLine("Comisión Organizadora - XXXIII JIIS")
        if (props.contactEmail.isNotBlank()) appendLine("Dudas: ${props.contactEmail.trim()}")
    }

    companion object {
        const val SUBJECT = "¡Bienvenido a la XXXIII JIIS! Tus datos de acceso a la app"

        /** "ESTEPHANY VALERIA" -> "Estephany Valeria" */
        fun titleCase(raw: String): String =
            raw.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
                .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
    }
}
