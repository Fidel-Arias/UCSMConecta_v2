package com.ucsm.conecta.ucsmconecta.participantcongress.application

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Un QR a incluir en el ZIP: el nombre visible del participante, su documento y la imagen PNG. */
class QrZipEntry(
    val fullName: String,
    val documentNumber: String,
    val png: ByteArray
)

/** Arma el ZIP de códigos QR con un archivo por participante, nombrado con su nombre. */
object QrZipExporter {

    private const val MAX_NAME_LENGTH = 100
    private val illegalChars = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")

    /**
     * Nombre de archivo seguro para Windows, macOS y Linux. Si no queda nada, usa el documento.
     */
    fun safeName(fullName: String, documentNumber: String): String {
        val cleaned = fullName
            .replace(illegalChars, " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trimEnd('.')
            .take(MAX_NAME_LENGTH)
            .trim()
        return cleaned.ifBlank { documentNumber }
    }

    /**
     * Nombres de archivo en el mismo orden de [entries]. Si varios participantes tienen el mismo nombre,
     * todos ellos llevan su documento al final para distinguirlos.
     */
    fun fileNames(entries: List<QrZipEntry>): List<String> {
        val base = entries.map { safeName(it.fullName, it.documentNumber) }
        val repeated = base.groupingBy { it.lowercase() }.eachCount().filterValues { it > 1 }.keys
        val taken = HashSet<String>()
        return entries.mapIndexed { i, entry ->
            var name = if (base[i].lowercase() in repeated) "${base[i]} - ${entry.documentNumber}" else base[i]
            var n = 2
            while (!taken.add(name.lowercase())) name = "${base[i]} - ${entry.documentNumber} ($n)".also { n++ }
            "$name.png"
        }
    }

    /**
     * @param skipped nombres de participantes sin QR configurado: se listan en LEEME.txt si hay alguno.
     */
    fun zip(entries: List<QrZipEntry>, skipped: List<String> = emptyList()): ByteArray {
        val names = fileNames(entries)
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            entries.forEachIndexed { i, entry ->
                zip.putNextEntry(ZipEntry(names[i]))
                zip.write(entry.png)
                zip.closeEntry()
            }
            if (skipped.isNotEmpty()) {
                zip.putNextEntry(ZipEntry("LEEME.txt"))
                zip.write(
                    ("No se incluyeron por no tener código QR configurado:\n" + skipped.joinToString("\n") { "- $it" })
                        .toByteArray(Charsets.UTF_8)
                )
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }
}
