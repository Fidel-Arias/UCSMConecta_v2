package com.ucsm.conecta.ucsmconecta.credentialmail.application

import com.ucsm.conecta.ucsmconecta.credentialmail.config.MailProperties
import org.thymeleaf.spring6.SpringTemplateEngine
import org.thymeleaf.templatemode.TemplateMode
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CredentialMailRendererTest {

    private val engine = SpringTemplateEngine().apply {
        setTemplateResolver(ClassLoaderTemplateResolver().apply {
            prefix = "templates/"
            suffix = ".html"
            templateMode = TemplateMode.HTML
            characterEncoding = "UTF-8"
        })
    }

    private fun renderer(props: MailProperties = MailProperties()) = CredentialMailRenderer(engine, props)

    @Test
    fun `saluda por el nombre en formato titulo y avisa que la contraseña es el DNI`() {
        val mail = renderer().render("ESTEPHANY VALERIA", "estephany@gmail.com")

        assertTrue(mail.html.contains("Estephany Valeria"))
        assertTrue(mail.html.contains("estephany@gmail.com"))
        assertTrue(mail.html.contains("tu número de DNI"))
        assertTrue(mail.html.contains("cid:encabezado"))
        assertTrue(mail.text.contains("Contraseña: tu número de DNI"))
    }

    @Test
    fun `no escribe la contraseña real ni deja enlaces vacíos cuando faltan datos`() {
        val html = renderer().render("Ana", "ana@mail.com").html

        assertFalse(html.contains("DESCARGAR APK"))
        assertFalse(html.contains("VER VIDEO DE USO"))
        assertFalse(html.contains("¿Dudas?"))
        assertFalse(html.contains("📅"))
    }

    @Test
    fun `muestra los botones, la fecha y el contacto cuando están configurados`() {
        val html = renderer(
            MailProperties(
                eventDate = "12 al 14 de noviembre",
                eventPlace = "Auditorio Santa María",
                apkUrl = "https://ucsmconecta.org.pe/app.apk",
                videoUrl = "https://youtu.be/abc",
                contactEmail = "info@ucsmconecta.org.pe"
            )
        ).render("Ana", "ana@mail.com").html

        assertTrue(html.contains("href=\"https://ucsmconecta.org.pe/app.apk\""))
        assertTrue(html.contains("href=\"https://youtu.be/abc\""))
        assertTrue(html.contains("12 al 14 de noviembre"))
        assertTrue(html.contains("Auditorio Santa María"))
        assertTrue(html.contains("mailto:info@ucsmconecta.org.pe"))
    }

    @Test
    fun `el bloque del QR aparece solo cuando hay QR`() {
        val con = renderer().render("Ana", "ana@mail.com", hasQr = true)
        val sin = renderer().render("Ana", "ana@mail.com", hasQr = false)

        assertTrue(con.html.contains("cid:qr"))
        assertTrue(con.text.contains("QR"))
        assertFalse(sin.html.contains("cid:qr"))
    }

    @Test
    fun `incluye el enlace para quienes usan iOS`() {
        val mail = renderer(MailProperties(iosUrl = "https://student.ucsmconecta.org.pe")).render("Ana", "ana@mail.com")

        assertTrue(mail.html.contains("Si eres iOS puedes ingresar a este link"))
        assertTrue(mail.html.contains("href=\"https://student.ucsmconecta.org.pe\""))
        assertTrue(mail.text.contains("Si eres iOS puedes ingresar a este link: https://student.ucsmconecta.org.pe"))
        assertFalse(renderer().render("Ana", "ana@mail.com").html.contains("Si eres iOS"))
    }

    @Test
    fun `escapa el HTML del nombre`() {
        val html = renderer().render("<script>alert(1)</script>", "x@y.com").html
        assertFalse(html.contains("<script>alert"))
    }

    @Test
    fun `titleCase`() {
        assertEquals("José Luis", CredentialMailRenderer.titleCase("  JOSÉ   LUIS "))
    }
}
