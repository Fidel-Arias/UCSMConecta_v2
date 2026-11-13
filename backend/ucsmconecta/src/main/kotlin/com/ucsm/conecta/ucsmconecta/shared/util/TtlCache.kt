package com.ucsm.conecta.ucsmconecta.shared.util

import java.time.Duration
import java.util.concurrent.ConcurrentHashMap

/**
 * Caché en memoria con caducidad. Si varios hilos piden la misma clave a la vez tras caducar,
 * solo uno la recalcula (el resto espera y reutiliza el resultado), así una avalancha de lecturas
 * no se convierte en una avalancha de consultas a la base de datos.
 *
 * shortcut: sin tope de tamaño ni limpieza de claves viejas; vale para pocas claves (un congreso),
 * no para claves por usuario.
 */
class TtlCache<K : Any, V : Any>(
    private val ttl: Duration,
    private val nanoTime: () -> Long = System::nanoTime
) {
    private class Entry<V>(val value: V, val createdAt: Long)

    private val entries = ConcurrentHashMap<K, Entry<V>>()

    private fun fresh(entry: Entry<V>?): Boolean = entry != null && nanoTime() - entry.createdAt < ttl.toNanos()

    fun get(key: K, load: () -> V): V {
        entries[key]?.takeIf { fresh(it) }?.let { return it.value }
        // compute bloquea solo esta clave mientras se carga; si load falla, no se guarda nada
        return entries.compute(key) { _, old -> if (fresh(old)) old else Entry(load(), nanoTime()) }!!.value
    }
}
