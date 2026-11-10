package com.ucsm.conecta.ucsmconecta.credentialmail.config

import org.springframework.boot.context.properties.bind.Binder
import org.springframework.boot.context.properties.bind.PropertySourcesPlaceholdersResolver
import org.springframework.boot.context.properties.source.ConfigurationPropertySources
import org.springframework.boot.env.YamlPropertySourceLoader
import org.springframework.core.env.MutablePropertySources
import org.springframework.core.io.ClassPathResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Verifica que el application.yml real se lee bien: orden, servidores y que sin claves nada queda activo. */
class MailPropertiesBindingTest {

    private fun bind(): MailProperties {
        val sources = MutablePropertySources()
        YamlPropertySourceLoader().load("application", ClassPathResource("application.yml")).forEach { sources.addLast(it) }
        return Binder(ConfigurationPropertySources.from(sources), PropertySourcesPlaceholdersResolver(sources))
            .bind("app.mail", MailProperties::class.java).get()
    }

    @Test
    fun `los proveedores van en orden de preferencia con sus servidores y cuotas`() {
        val providers = bind().providers

        assertEquals(listOf("brevo", "resend", "smtp2go", "mailjet"), providers.map { it.key })
        val byKey = providers.associateBy { it.key }
        assertEquals("smtp-relay.brevo.com", byKey.getValue("brevo").host)
        assertEquals(300, byKey.getValue("brevo").dailyLimit)
        assertEquals("smtp.resend.com", byKey.getValue("resend").host)
        assertEquals("resend", byKey.getValue("resend").username)
        assertEquals(100, byKey.getValue("resend").dailyLimit)
        assertEquals("mail.smtp2go.com", byKey.getValue("smtp2go").host)
        assertEquals("in-v3.mailjet.com", byKey.getValue("mailjet").host)
    }

    @Test
    fun `el enlace de iOS viene configurado por defecto`() {
        assertEquals("https://student.ucsmconecta.org.pe", bind().iosUrl)
    }

    @Test
    fun `sin claves ningun proveedor se considera utilizable`() {
        assertFalse(bind().providers.any { it.usable })
    }

    @Test
    fun `un proveedor sin servidor no es utilizable aunque tenga claves`() {
        val sinServidor = MailProviderProperties(
            key = "otro", name = "Otro", host = "", username = "u", password = "p", dailyLimit = 100, enabled = true
        )
        assertFalse(sinServidor.usable)
        assertTrue(sinServidor.copy(host = "smtp.ejemplo.com").usable)
    }
}
