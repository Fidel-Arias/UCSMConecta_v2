package com.ucsm.conecta.ucsmconecta.participantcongress.application

import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import kotlin.test.Test
import kotlin.test.assertEquals

class QrZipExporterTest {

    private fun entry(name: String, doc: String) = QrZipEntry(name, doc, byteArrayOf(1, 2, 3))

    private fun readZip(bytes: ByteArray): Map<String, String> {
        val result = linkedMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            generateSequence { zip.nextEntry }.forEach { e -> result[e.name] = zip.readBytes().decodeToString() }
        }
        return result
    }

    @Test
    fun `quita caracteres no permitidos y espacios sobrantes`() {
        assertEquals("Ana Perez Lopez", QrZipExporter.safeName("  Ana   Perez/Lopez? ", "1"))
        assertEquals("Jose Nunez", QrZipExporter.safeName("Jose: \"Nunez\"...", "1"))
    }

    @Test
    fun `sin nombre usa el documento`() {
        assertEquals("70123456", QrZipExporter.safeName("???", "70123456"))
    }

    @Test
    fun `nombres repetidos llevan el documento para distinguirse`() {
        val names = QrZipExporter.fileNames(
            listOf(entry("Luis Quispe", "1"), entry("luis quispe", "2"), entry("Rosa Mamani", "3"))
        )
        assertEquals(listOf("Luis Quispe - 1.png", "luis quispe - 2.png", "Rosa Mamani.png"), names)
    }

    @Test
    fun `el zip trae un archivo por participante y un LEEME con los omitidos`() {
        val zip = QrZipExporter.zip(listOf(entry("Ana Ruiz", "1"), entry("Beto Diaz", "2")), listOf("Carla Soto"))
        val files = readZip(zip)
        assertEquals(listOf("Ana Ruiz.png", "Beto Diaz.png", "LEEME.txt"), files.keys.toList())
        assertEquals(true, files.getValue("LEEME.txt").contains("Carla Soto"))
    }

    @Test
    fun `sin omitidos no agrega LEEME`() {
        val files = readZip(QrZipExporter.zip(listOf(entry("Ana Ruiz", "1"))))
        assertEquals(listOf("Ana Ruiz.png"), files.keys.toList())
    }
}
