package org.ucsmconecta.util

import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Parsea un string ISO 8601 en (fecha, hora) legibles convertidos a hora de Perú (America/Lima / UTC-5).
 */
@OptIn(kotlin.time.ExperimentalTime::class)
fun parseCreatedAt(createdAt: String): Pair<String, String> {
    return try {
        val instant = try {
            Instant.parse(createdAt)
        } catch (_: Exception) {
            val isoString = if (!createdAt.endsWith("Z") && !createdAt.contains("+")) "${createdAt}Z" else createdAt
            Instant.parse(isoString)
        }
        val peruTimeZone = TimeZone.of("America/Lima")
        val localDateTime = instant.toLocalDateTime(peruTimeZone)

        val day = localDateTime.dayOfMonth.toString().padStart(2, '0')
        val month = localDateTime.monthNumber.toString().padStart(2, '0')
        val year = localDateTime.year

        val hour = localDateTime.hour.toString().padStart(2, '0')
        val minute = localDateTime.minute.toString().padStart(2, '0')

        val formattedDate = "$day/$month/$year"
        val formattedTime = "$hour:$minute"
        Pair(formattedDate, formattedTime)
    } catch (e: Exception) {
        try {
            val parts = createdAt.split("T")
            val datePart = parts[0]
            val timePart = parts.getOrElse(1) { "00:00" }.substring(0, 5)
            val dateParts = datePart.split("-")
            val formattedDate = "${dateParts.getOrElse(2) { "01" }}/${dateParts.getOrElse(1) { "01" }}/${dateParts.getOrElse(0) { "2026" }}"
            Pair(formattedDate, timePart)
        } catch (_: Exception) {
            Pair(createdAt, "")
        }
    }
}