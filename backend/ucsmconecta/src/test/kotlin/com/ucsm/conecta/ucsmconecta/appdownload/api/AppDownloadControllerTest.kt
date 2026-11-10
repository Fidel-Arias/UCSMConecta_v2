package com.ucsm.conecta.ucsmconecta.appdownload.api

import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AppDownloadControllerTest {

    @Test
    fun `sirve el APK con su tipo y nombre`(@TempDir dir: File) {
        val apk = File(dir, "UCSMConecta.apk").apply { writeBytes(ByteArray(1024) { 7 }) }

        val response = AppDownloadController(apk.absolutePath, "").downloadApk()

        assertEquals(200, response.statusCode.value())
        assertEquals("application/vnd.android.package-archive", response.headers.contentType.toString())
        assertEquals(1024L, response.headers.contentLength)
        assertEquals(true, response.headers.getFirst("Content-Disposition")!!.contains("UCSMConecta.apk"))
    }

    @Test
    fun `si el archivo no esta responde no encontrado`(@TempDir dir: File) {
        assertFailsWith<ResourceNotFoundException> {
            AppDownloadController(File(dir, "no-existe.apk").absolutePath, "").downloadApk()
        }
    }

    @Test
    fun `con una URL de redireccion el enlace viejo lleva al Drive, aunque no haya archivo local`(@TempDir dir: File) {
        val drive = "https://drive.google.com/file/d/abc/view?usp=sharing"

        val response = AppDownloadController(File(dir, "no-existe.apk").absolutePath, drive).downloadApk()

        assertEquals(302, response.statusCode.value())
        assertEquals(drive, response.headers.location.toString())
    }
}
