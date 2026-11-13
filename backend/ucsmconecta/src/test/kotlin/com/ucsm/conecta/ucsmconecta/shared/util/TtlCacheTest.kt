package com.ucsm.conecta.ucsmconecta.shared.util

import java.time.Duration
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TtlCacheTest {

    private val now = AtomicLong(0)
    private val cache = TtlCache<String, Int>(Duration.ofSeconds(10)) { now.get() }

    @Test
    fun `reutiliza el valor mientras no caduca y recalcula despues`() {
        val loads = AtomicInteger()
        assertEquals(1, cache.get("a") { loads.incrementAndGet() })
        now.addAndGet(Duration.ofSeconds(9).toNanos())
        assertEquals(1, cache.get("a") { loads.incrementAndGet() })
        now.addAndGet(Duration.ofSeconds(2).toNanos())
        assertEquals(2, cache.get("a") { loads.incrementAndGet() })
        assertEquals(2, loads.get())
    }

    @Test
    fun `claves distintas no se mezclan y un error no se guarda`() {
        assertEquals(1, cache.get("a") { 1 })
        assertEquals(2, cache.get("b") { 2 })
        assertFailsWith<IllegalStateException> { cache.get("c") { error("falla la carga") } }
        assertEquals(3, cache.get("c") { 3 })
    }

    @Test
    fun `con 100 peticiones simultaneas tras caducar solo una recalcula`() {
        val loads = AtomicInteger()
        val pool = Executors.newFixedThreadPool(32)
        val start = CountDownLatch(1)
        val results = (1..100).map {
            pool.submit<Int> { start.await(); cache.get("a") { Thread.sleep(50); loads.incrementAndGet() } }
        }
        start.countDown()
        results.forEach { assertEquals(1, it.get(10, TimeUnit.SECONDS)) }
        pool.shutdown()
        assertEquals(1, loads.get())
    }
}
