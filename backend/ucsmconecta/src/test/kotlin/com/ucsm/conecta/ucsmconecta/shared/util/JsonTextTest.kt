package com.ucsm.conecta.ucsmconecta.shared.util

import java.time.Instant
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals

class JsonTextTest {

    @Test
    fun `arma objetos con textos numeros booleanos y nulos`() {
        assertEquals("""{"a":"x","b":3,"c":true,"d":null,"e":1.5}""", JsonText.obj("a" to "x", "b" to 3, "c" to true, "d" to null, "e" to 1.5))
    }

    @Test
    fun `escapa comillas, barras y saltos de linea para que el JSON sea valido`() {
        assertEquals("""{"m":"dijo \"hola\"\\ y\nfin"}""", JsonText.obj("m" to "dijo \"hola\"\\ y\nfin"))
        assertEquals("""{"m":"\u0001"}""", JsonText.obj("m" to "\u0001"))
    }

    @Test
    fun `fechas y UUID van como texto y anida mapas y listas`() {
        val id = UUID.fromString("0198f6b4-7c01-7000-8000-000000000001")
        val out = JsonText.obj("id" to id, "at" to Instant.parse("2026-11-12T15:00:00Z"), "x" to mapOf("y" to listOf(1, 2)))
        assertEquals("""{"id":"0198f6b4-7c01-7000-8000-000000000001","at":"2026-11-12T15:00:00Z","x":{"y":[1,2]}}""", out)
    }
}
