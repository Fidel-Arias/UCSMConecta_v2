package com.ucsm.conecta.ucsmconecta.shared.util

import java.time.Instant
import java.time.temporal.Temporal
import java.util.UUID

/**
 * Arma el JSON de los registros de auditoría sin depender de la versión de Jackson.
 * Acepta String, números, Boolean, null, Instant/UUID/fechas (como texto), mapas y listas.
 */
object JsonText {

    fun obj(vararg pairs: Pair<String, Any?>): String = write(linkedMapOf(*pairs))

    fun write(value: Any?): String = StringBuilder().also { append(it, value) }.toString()

    private fun append(sb: StringBuilder, value: Any?) {
        when (value) {
            null -> sb.append("null")
            is Boolean, is Int, is Long, is Short, is Byte -> sb.append(value.toString())
            is Double -> sb.append(if (value.isFinite()) value.toString() else "null")
            is Float -> sb.append(if (value.isFinite()) value.toString() else "null")
            is Map<*, *> -> {
                sb.append('{')
                var first = true
                for ((k, v) in value) {
                    if (!first) sb.append(',')
                    first = false
                    quote(sb, k.toString()); sb.append(':'); append(sb, v)
                }
                sb.append('}')
            }
            is Iterable<*> -> {
                sb.append('[')
                var first = true
                for (v in value) { if (!first) sb.append(','); first = false; append(sb, v) }
                sb.append(']')
            }
            is Instant, is UUID, is Temporal, is Enum<*> -> quote(sb, value.toString())
            else -> quote(sb, value.toString())
        }
    }

    private fun quote(sb: StringBuilder, s: String) {
        sb.append('"')
        for (c in s) {
            when {
                c == '"' -> sb.append("\\\"")
                c == '\\' -> sb.append("\\\\")
                c == '\n' -> sb.append("\\n")
                c == '\r' -> sb.append("\\r")
                c == '\t' -> sb.append("\\t")
                c < ' ' || c == ' ' || c == ' ' -> sb.append(String.format("\\u%04x", c.code))
                else -> sb.append(c)
            }
        }
        sb.append('"')
    }
}
