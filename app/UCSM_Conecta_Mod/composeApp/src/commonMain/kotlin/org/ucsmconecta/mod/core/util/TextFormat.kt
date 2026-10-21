package org.ucsmconecta.mod.core.util

/**
 * Nombres propios: la inicial de cada palabra en mayúscula y el resto en minúscula
 * (p. ej. "mARÍA josé" → "María José"). Respeta los espacios tal como se escriben, de modo que
 * se puede usar mientras el usuario teclea. También capitaliza tras un guion.
 */
fun String.toTitleCase(): String {
    val result = StringBuilder(length)
    var capitalizeNext = true
    for (ch in this) {
        result.append(if (capitalizeNext) ch.uppercaseChar() else ch.lowercaseChar())
        capitalizeNext = ch.isWhitespace() || ch == '-'
    }
    return result.toString()
}
