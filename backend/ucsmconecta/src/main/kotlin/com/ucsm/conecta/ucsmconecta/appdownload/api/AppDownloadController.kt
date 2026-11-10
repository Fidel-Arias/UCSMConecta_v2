package com.ucsm.conecta.ucsmconecta.appdownload.api

import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.io.FileSystemResource
import org.springframework.core.io.Resource
import org.springframework.http.ContentDisposition
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.io.File
import java.net.URI

/**
 * Enlace público del APK que va en los correos (pesa decenas de MB: ningún proveedor ni Gmail aceptan un
 * adjunto así, y Gmail bloquea los .apk). Si hay una URL de redirección (Drive), redirige allí, así los
 * correos ya enviados siguen funcionando aunque el archivo cambie de lugar; si no, sirve el archivo local
 * con soporte para reanudar la descarga (Range).
 */
@RestController
@RequestMapping("/api/v2/public/app")
class AppDownloadController(
    @Value("\${app.downloads.apk-path}") private val apkPath: String,
    @Value("\${app.downloads.apk-redirect-url:}") private val redirectUrl: String = ""
) {

    @GetMapping("/UCSMConecta.apk")
    fun downloadApk(): ResponseEntity<Resource> {
        if (redirectUrl.isNotBlank()) {
            return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(redirectUrl.trim())).build()
        }
        val file = File(apkPath)
        if (!file.isFile || !file.canRead()) {
            throw ResourceNotFoundException(errorCode = "APP_NOT_AVAILABLE", message = "La app aún no está disponible para descargar")
        }
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType("application/vnd.android.package-archive"))
            .contentLength(file.length())
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("UCSMConecta.apk").build().toString())
            .body(FileSystemResource(file))
    }
}
