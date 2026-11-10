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

    private fun attachmentNames(part: Part, found: MutableList<String> = mutableListOf()): List<String> {
        val content = part.content
        if (content is Multipart) {
            for (i in 0 until content.count) attachmentNames(content.getBodyPart(i), found)
        } else if (Part.ATTACHMENT.equals(part.disposition, ignoreCase = true)) {
            part.fileName?.let { found.add(it) }
        }
        return found
    }

    @Test
    fun `incrusta el QR en el cuerpo y lo adjunta como imagen`() {
        val sender = CredentialMailSender(MailProperties())
        val message = sender.buildMessage(
            JavaMailSenderImpl(),
            "estudiante@gmail.com",
            RenderedMail("Asunto", "<img src=\"cid:qr\">", "texto"),
            byteArrayOf(1, 2, 3),
            "QR-Ana.png"
        )
        message.saveChanges()

        assertTrue(inlineIds(message).any { it.contains("qr") })
        assertEquals(listOf("QR-Ana.png"), attachmentNames(message))
    }

    @Test
    fun `sin QR no hay adjuntos`() {
        val sender = CredentialMailSender(MailProperties())
        val message = sender.buildMessage(JavaMailSenderImpl(), "a@b.com", RenderedMail("Asunto", "<p>x</p>", "x"))
        message.saveChanges()
        assertEquals(emptyList(), attachmentNames(message))
    }

    @Test
    fun `el nombre del archivo del QR es seguro y sin tildes`() {
        assertEquals("QR-Jose-Nunez.png", CredentialMailSender.qrFileName("JOSÉ  NÚÑEZ"))
        assertEquals("QR-UCSMConecta.png", CredentialMailSender.qrFileName("???"))
    }

    @Test
    fun `sin credenciales ningun proveedor queda disponible`() {
        val sender = CredentialMailSender(MailProperties())
        assertTrue(!sender.isUsable("brevo"))
    }
}
