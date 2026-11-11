package com.ucsm.conecta.ucsmconecta.credentialmail.application

import com.ucsm.conecta.ucsmconecta.credentialmail.config.MailProperties
import com.ucsm.conecta.ucsmconecta.credentialmail.config.MailProviderProperties
import jakarta.mail.internet.MimeMessage
import org.springframework.core.io.ByteArrayResource
import org.springframework.core.io.ClassPathResource
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.mail.javamail.JavaMailSenderImpl
import org.springframework.mail.javamail.MimeMessageHelper
import org.springframework.stereotype.Component

/** Envía el correo de credenciales por el SMTP de cada proveedor. */
@Component
class CredentialMailSender(
    private val props: MailProperties
) {

    private val headerImage: ByteArray =
        ClassPathResource("mail/encabezado-jinis.jpg").inputStream.use { it.readBytes() }

    private val senders: Map<String, JavaMailSenderImpl> =
        props.providers.filter { it.usable }.associate { it.key to smtpSender(it) }

    fun isUsable(providerKey: String): Boolean = providerKey in senders

    fun send(providerKey: String, to: String, mail: RenderedMail, qrPng: ByteArray? = null) {
        val sender = senders[providerKey] ?: error("Proveedor de correo no disponible: $providerKey")
        sender.send(buildMessage(sender, to, mail, qrPng))
    }

    /** Se conecta y se autentica con el proveedor sin enviar ningún correo. */
    fun testConnection(providerKey: String) {
        val sender = senders[providerKey] ?: error("Proveedor de correo no disponible: $providerKey")
        sender.testConnection()
    }

    internal fun buildMessage(
        sender: JavaMailSender,
        to: String,
        mail: RenderedMail,
        qrPng: ByteArray? = null
    ): MimeMessage {
        val message = sender.createMimeMessage()
        val helper = MimeMessageHelper(message, true, "UTF-8")
        helper.setFrom(props.from, props.fromName)
        if (props.replyTo.isNotBlank()) helper.setReplyTo(props.replyTo.trim())
        helper.setTo(to)
        helper.setSubject(mail.subject)
        helper.setText(mail.text, mail.html)
        helper.addInline("encabezado", ByteArrayResource(headerImage), "image/jpeg")
        if (qrPng != null) {
            // Solo incrustado: sin adjunto el correo pesa menos y los filtros lo puntúan mejor
            helper.addInline("qr", ByteArrayResource(qrPng), "image/png")
        }
        return message
    }

    private fun smtpSender(p: MailProviderProperties) = JavaMailSenderImpl().apply {
        host = p.host
        port = p.port
        username = p.username
        password = p.password
        defaultEncoding = "UTF-8"
        javaMailProperties.apply {
            put("mail.transport.protocol", "smtp")
            put("mail.smtp.auth", "true")
            put("mail.smtp.starttls.enable", "true")
            put("mail.smtp.starttls.required", "true")
            put("mail.smtp.connectiontimeout", "10000")
            put("mail.smtp.timeout", "20000")
            put("mail.smtp.writetimeout", "20000")
        }
    }
}
