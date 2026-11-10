package com.ucsm.conecta.ucsmconecta.credentialmail.application

import com.ucsm.conecta.ucsmconecta.credentialmail.config.MailProperties
import jakarta.mail.Multipart
import jakarta.mail.Part
import jakarta.mail.internet.InternetAddress
import org.springframework.mail.javamail.JavaMailSenderImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CredentialMailSenderTest {

    private fun inlineIds(part: Part, found: MutableList<String> = mutableListOf()): List<String> {
        val content = part.content
        if (content is Multipart) {
            for (i in 0 until content.count) inlineIds(content.getBodyPart(i), found)
        } else {
            part.getHeader("Content-ID")?.firstOrNull()?.let { found.add(it) }
        }
        return found
    }

    @Test
    fun `arma el mensaje con el remitente del dominio y el encabezado incrustado`() {
        val sender = CredentialMailSender(MailProperties(from = "info@ucsmconecta.org.pe", fromName = "UCSMConecta"))
        val message = sender.buildMessage(
            JavaMailSenderImpl(),
            "estudiante@gmail.com",
            RenderedMail("Asunto", "<p>cuerpo</p><img src=\"cid:encabezado\">", "cuerpo")
        )
        message.saveChanges()

        val from = message.from.single() as InternetAddress
        assertEquals("info@ucsmconecta.org.pe", from.address)
        assertEquals("UCSMConecta", from.personal)
        assertEquals("estudiante@gmail.com", (message.allRecipients.single() as InternetAddress).address)
        assertEquals("Asunto", message.subject)
        assertTrue(inlineIds(message).any { it.contains("encabezado") })
    }

    @Test
    fun `sin credenciales ningun proveedor queda disponible`() {
        val sender = CredentialMailSender(MailProperties())
        assertTrue(!sender.isUsable("brevo"))
    }
}
