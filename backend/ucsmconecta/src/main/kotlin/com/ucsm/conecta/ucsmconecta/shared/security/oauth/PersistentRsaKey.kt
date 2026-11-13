package com.ucsm.conecta.ucsmconecta.shared.security.oauth

import com.nimbusds.jose.jwk.JWK
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator
import org.slf4j.LoggerFactory
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.UUID

/**
 * Clave RSA con la que se firman los JWT. Antes se generaba nueva en cada arranque, así que cada reinicio
 * invalidaba todos los tokens y obligaba a TODOS los usuarios a iniciar sesión a la vez.
 * Ahora se guarda en un archivo (JWK, solo lectura/escritura del dueño) y se reutiliza.
 *
 * Rotar la clave (borrar el archivo y reiniciar) cierra la sesión de todos: sirve de "botón de emergencia".
 */
object PersistentRsaKey {

    private val log = LoggerFactory.getLogger(PersistentRsaKey::class.java)

    fun loadOrCreate(path: Path): RSAKey {
        if (Files.isRegularFile(path)) {
            try {
                val key = JWK.parse(Files.readString(path)) as RSAKey
                require(key.isPrivate) { "el archivo no contiene la clave privada" }
                return key
            } catch (e: Exception) {
                log.warn("No se pudo leer la clave JWT de {} ({}); se genera una nueva", path, e.message)
            }
        }
        val key = RSAKeyGenerator(2048).keyID(UUID.randomUUID().toString()).generate()
        try {
            save(path, key)
            log.info("Clave JWT nueva guardada en {}", path)
        } catch (e: Exception) {
            // shortcut: sin ruta escribible la clave solo vive en memoria (como antes); montar un volumen en esa ruta
            log.warn("No se pudo guardar la clave JWT en {} ({}): los tokens no sobrevivirán a un reinicio", path, e.message)
        }
        return key
    }

    private fun save(path: Path, key: RSAKey) {
        val dir = path.toAbsolutePath().parent
        Files.createDirectories(dir)
        // createTempFile ya crea el archivo solo legible por el dueño
        val tmp = Files.createTempFile(dir, "jwk", ".tmp")
        Files.writeString(tmp, key.toJSONString())
        Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }
}
