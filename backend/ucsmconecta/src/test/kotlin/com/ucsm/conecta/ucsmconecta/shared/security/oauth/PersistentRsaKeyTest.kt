package com.ucsm.conecta.ucsmconecta.shared.security.oauth

import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermission
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class PersistentRsaKeyTest {

    private val dir = Files.createTempDirectory("jwk-test")

    @Test
    fun `la clave guardada se reutiliza en el siguiente arranque`() {
        val path = dir.resolve("keys/jwk.json")
        val first = PersistentRsaKey.loadOrCreate(path)
        val second = PersistentRsaKey.loadOrCreate(path)

        assertEquals(first.keyID, second.keyID)
        assertEquals(first.toRSAPublicKey().modulus, second.toRSAPublicKey().modulus)
        assertTrue(second.isPrivate)
    }

    @Test
    fun `el archivo solo es legible por el dueno`() {
        val path = dir.resolve("jwk.json")
        PersistentRsaKey.loadOrCreate(path)
        val perms = Files.getPosixFilePermissions(path)
        assertEquals(setOf(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE), perms)
    }

    @Test
    fun `un archivo danado no impide arrancar y se guarda una clave nueva`() {
        val path = dir.resolve("jwk.json")
        Files.writeString(path, "esto no es un JWK")
        val key = PersistentRsaKey.loadOrCreate(path)
        assertTrue(key.isPrivate)
        assertEquals(key.keyID, PersistentRsaKey.loadOrCreate(path).keyID)
    }

    @Test
    fun `si no se puede escribir la ruta, devuelve una clave en memoria y no falla`() {
        val blocker = dir.resolve("es-un-archivo").also { Files.writeString(it, "x") }
        val a = PersistentRsaKey.loadOrCreate(blocker.resolve("jwk.json"))
        val b = PersistentRsaKey.loadOrCreate(blocker.resolve("jwk.json"))
        assertTrue(a.isPrivate)
        assertNotEquals(a.keyID, b.keyID)
    }
}
