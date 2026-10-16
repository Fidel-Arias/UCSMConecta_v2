package com.ucsm.conecta.ucsmconecta.participantcongress.application

import com.google.zxing.BarcodeFormat
import com.google.zxing.client.j2se.MatrixToImageWriter
import com.google.zxing.qrcode.QRCodeWriter
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.HexFormat
import java.util.UUID

data class QrGenerationResult(
    val rawToken: String,
    val tokenHash: String,
    val imagePath: String
)

@Service
class QrGeneratorService(
    @Value("\${app.qr.storage-dir:/var/ucsmconecta/qrcodes}")
    private val configuredStorageDirectory: String
) {

    private val log = LoggerFactory.getLogger(QrGeneratorService::class.java)
    private val secureRandom = SecureRandom()

    private fun getStorageDirectory(): File {
        // 1. Intentar usar la ruta oficial (/var/ucsmconecta/qrcodes o app.qr.storage-dir)
        val primaryDir = File(configuredStorageDirectory)
        try {
            if (!primaryDir.exists()) {
                primaryDir.mkdirs()
            }
            if (primaryDir.exists() && primaryDir.canWrite()) {
                return primaryDir
            } else {
                log.warn(
                    "El directorio de QR oficial '$configuredStorageDirectory' existe pero no tiene permisos de escritura para el usuario actual. " +
                    "Para otorgar permisos en Linux ejecute: sudo chmod -R 777 /var/ucsmconecta o sudo chown -R \$USER /var/ucsmconecta"
                )
            }
        } catch (e: Exception) {
            log.warn("No se pudo acceder o crear '$configuredStorageDirectory': ${e.message}")
        }

        // 2. Fallback al directorio local ~/.ucsmconecta/qrcodes
        try {
            val userHomeDir = File(System.getProperty("user.home"), ".ucsmconecta/qrcodes")
            if (!userHomeDir.exists()) {
                userHomeDir.mkdirs()
            }
            if (userHomeDir.exists() && userHomeDir.canWrite()) {
                return userHomeDir
            }
        } catch (e: Exception) {
            log.warn("No se pudo acceder o crear ~/.ucsmconecta/qrcodes: ${e.message}")
        }

        // 3. Fallback final al directorio temporal /tmp/ucsmconecta/qrcodes
        val tmpDir = File(System.getProperty("java.io.tmpdir"), "ucsmconecta/qrcodes")
        if (!tmpDir.exists()) {
            tmpDir.mkdirs()
        }
        return tmpDir
    }

    /**
     * Genera un token aleatorio, calcula su hash SHA-256 y exporta la imagen PNG del QR en disco.
     */
    fun generateAndSaveQrCode(participantCongressCode: UUID): QrGenerationResult {
        // 1. Generar token aleatorio (32 bytes = 64 caracteres hex)
        val tokenBytes = ByteArray(32)
        secureRandom.nextBytes(tokenBytes)
        val rawToken = HexFormat.of().formatHex(tokenBytes)

        // 2. Calcular Hash SHA-256
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(rawToken.toByteArray(Charsets.UTF_8))
        val tokenHash = HexFormat.of().formatHex(hashBytes)

        // 3. Obtener directorio seguro con permisos de escritura
        val dir = getStorageDirectory()

        // 4. Renderizar imagen QR física con ZXing (300x300 px)
        val file = File(dir, "$participantCongressCode.png")
        try {
            val qrCodeWriter = QRCodeWriter()
            val bitMatrix = qrCodeWriter.encode(rawToken, BarcodeFormat.QR_CODE, 300, 300)
            MatrixToImageWriter.writeToPath(bitMatrix, "PNG", file.toPath())
            log.info("Código QR generado exitosamente en: ${file.absolutePath}")
        } catch (e: Exception) {
            log.error("Fallo al guardar imagen QR en ${file.absolutePath}. Reintentando en directorio temporal...", e)
            val fallbackDir = File(System.getProperty("java.io.tmpdir"), "ucsmconecta/qrcodes")
            fallbackDir.mkdirs()
            val fallbackFile = File(fallbackDir, "$participantCongressCode.png")
            val bitMatrix = QRCodeWriter().encode(rawToken, BarcodeFormat.QR_CODE, 300, 300)
            MatrixToImageWriter.writeToPath(bitMatrix, "PNG", fallbackFile.toPath())
            return QrGenerationResult(
                rawToken = rawToken,
                tokenHash = tokenHash,
                imagePath = fallbackFile.absolutePath
            )
        }

        return QrGenerationResult(
            rawToken = rawToken,
            tokenHash = tokenHash,
            imagePath = file.absolutePath
        )
    }

    /**
     * Retorna los bytes de la imagen PNG del QR buscando en disco (/var, ~/.ucsmconecta, /tmp).
     * Si no existe en disco o falla la lectura, genera los bytes PNG en memoria con ZXing e intenta guardarlos en disco.
     * NUNCA lanza un error por permisos ni FileNotFound.
     */
    fun getQrImageBytes(participantCongressCode: UUID): ByteArray {
        val fileName = "$participantCongressCode.png"

        // 1. Ruta primaria configurada (/var/ucsmconecta/qrcodes o app.qr.storage-dir)
        val primaryFile = File(configuredStorageDirectory, fileName)
        if (primaryFile.exists() && primaryFile.isFile && primaryFile.canRead()) {
            try {
                return primaryFile.readBytes()
            } catch (e: Exception) {
                log.warn("Error al leer QR en ruta primaria ${primaryFile.absolutePath}: ${e.message}")
            }
        }

        // 2. Ruta alternativa en home (~/.ucsmconecta/qrcodes)
        val userHomeFile = File(File(System.getProperty("user.home"), ".ucsmconecta/qrcodes"), fileName)
        if (userHomeFile.exists() && userHomeFile.isFile && userHomeFile.canRead()) {
            try {
                return userHomeFile.readBytes()
            } catch (e: Exception) {
                log.warn("Error al leer QR en ruta home ${userHomeFile.absolutePath}: ${e.message}")
            }
        }

        // 3. Ruta alternativa temp (/tmp/ucsmconecta/qrcodes)
        val tmpFile = File(File(System.getProperty("java.io.tmpdir"), "ucsmconecta/qrcodes"), fileName)
        if (tmpFile.exists() && tmpFile.isFile && tmpFile.canRead()) {
            try {
                return tmpFile.readBytes()
            } catch (e: Exception) {
                log.warn("Error al leer QR en ruta temp ${tmpFile.absolutePath}: ${e.message}")
            }
        }

        // 4. Si no se encuentra en disco, generar los bytes PNG en memoria usando ZXing
        log.warn("Imagen QR para $participantCongressCode no encontrada en disco. Generando PNG en memoria...")
        val baos = java.io.ByteArrayOutputStream()
        val qrCodeWriter = QRCodeWriter()
        val bitMatrix = qrCodeWriter.encode(participantCongressCode.toString(), BarcodeFormat.QR_CODE, 300, 300)
        MatrixToImageWriter.writeToStream(bitMatrix, "PNG", baos)
        val bytes = baos.toByteArray()

        // Intentar guardar en disco para solicitudes posteriores
        try {
            val targetDir = getStorageDirectory()
            val targetFile = File(targetDir, fileName)
            if (targetDir.exists() && targetDir.canWrite()) {
                targetFile.writeBytes(bytes)
                log.info("Imagen QR persistida exitosamente en disco: ${targetFile.absolutePath}")
            }
        } catch (e: Exception) {
            log.warn("No se pudo guardar la imagen QR en disco, pero se retorna el PNG de memoria: ${e.message}")
        }

        return bytes
    }

    /**
     * Busca el archivo de imagen QR en disco o lo regenera.
     */
    fun getQrImageFile(participantCongressCode: UUID): File {
        val fileName = "$participantCongressCode.png"

        // 1. Ruta primaria configurada
        val primaryFile = File(configuredStorageDirectory, fileName)
        if (primaryFile.exists() && primaryFile.isFile && primaryFile.canRead()) {
            return primaryFile
        }

        // 2. Ruta alternativa en home
        val userHomeFile = File(File(System.getProperty("user.home"), ".ucsmconecta/qrcodes"), fileName)
        if (userHomeFile.exists() && userHomeFile.isFile && userHomeFile.canRead()) {
            return userHomeFile
        }

        // 3. Ruta alternativa temp
        val tmpFile = File(File(System.getProperty("java.io.tmpdir"), "ucsmconecta/qrcodes"), fileName)
        if (tmpFile.exists() && tmpFile.isFile && tmpFile.canRead()) {
            return tmpFile
        }

        // 4. Si no existe, escribir a targetDir
        val targetDir = getStorageDirectory()
        val targetFile = File(targetDir, fileName)
        try {
            val bytes = getQrImageBytes(participantCongressCode)
            if (targetDir.exists() && targetDir.canWrite()) {
                targetFile.writeBytes(bytes)
            }
        } catch (e: Exception) {
            log.error("Error al asegurar archivo QR en disco: ${e.message}")
        }
        return targetFile
    }
}
