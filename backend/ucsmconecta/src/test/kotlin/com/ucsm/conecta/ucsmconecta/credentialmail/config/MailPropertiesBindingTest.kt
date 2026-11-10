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

        assertEquals(listOf("brevo", "smtp2go", "mailjet"), providers.map { it.key })
        assertEquals("smtp-relay.brevo.com", providers[0].host)
        assertEquals(300, providers[0].dailyLimit)
        assertEquals("mail.smtp2go.com", providers[1].host)
        assertEquals(2525, providers[1].port)
        assertEquals(200, providers[1].dailyLimit)
        assertEquals("in-v3.mailjet.com", providers[2].host)
    }

    @Test
    fun `sin claves ningun proveedor se considera utilizable`() {
        assertFalse(bind().providers.any { it.usable })
    }
}
