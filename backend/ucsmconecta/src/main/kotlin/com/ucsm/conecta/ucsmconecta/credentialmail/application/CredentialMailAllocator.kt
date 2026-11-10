package com.ucsm.conecta.ucsmconecta.credentialmail.application

/** Reparte los correos entre los proveedores según la cuota que le queda a cada uno hoy. */
object CredentialMailAllocator {

    /**
     * @param remaining cuota restante por proveedor, en orden de preferencia (se agota el primero antes de pasar al siguiente).
     * @return el proveedor asignado a cada correo; si no hay cuota para todos, la lista es más corta que [count].
     */
    fun assign(count: Int, remaining: List<Pair<String, Int>>): List<String> {
        val result = ArrayList<String>(count)
        for ((key, quota) in remaining) {
            val take = minOf(quota.coerceAtLeast(0), count - result.size)
            repeat(take) { result.add(key) }
            if (result.size == count) break
        }
        return result
    }
}
