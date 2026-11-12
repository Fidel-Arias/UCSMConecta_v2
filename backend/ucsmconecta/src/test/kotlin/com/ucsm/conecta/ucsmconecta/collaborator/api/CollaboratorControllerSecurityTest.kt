package com.ucsm.conecta.ucsmconecta.collaborator.api

import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Evita volver a exponer la app de colaboradores a cualquier usuario autenticado (p. ej. un participante). */
class CollaboratorControllerSecurityTest {

    private val endpoints = CollaboratorController::class.java.declaredMethods.filter {
        it.isAnnotationPresent(GetMapping::class.java) || it.isAnnotationPresent(PostMapping::class.java) ||
            it.isAnnotationPresent(PutMapping::class.java) || it.isAnnotationPresent(PatchMapping::class.java) ||
            it.isAnnotationPresent(DeleteMapping::class.java)
    }

    @Test
    fun `todas las rutas de colaborador exigen un rol de personal`() {
        assertEquals(5, endpoints.size)
        endpoints.forEach { m ->
            val rule = m.getAnnotation(PreAuthorize::class.java)?.value
            assertTrue(rule != null && rule.startsWith("hasAnyRole("), "${m.name} no tiene @PreAuthorize con roles")
        }
    }

    @Test
    fun `ninguna ruta de colaborador admite al participante ni a un rol vacio`() {
        endpoints.forEach { m ->
            val rule = m.getAnnotation(PreAuthorize::class.java)!!.value
            assertFalse(rule.contains("PARTICIPANT") || rule.contains("isAuthenticated") || rule.contains("permitAll"), "${m.name}: $rule")
            assertTrue(rule.contains("'SUPER_ADMIN'") && rule.contains("'ADMIN'"), "${m.name} debe incluir a los administradores")
        }
    }

    @Test
    fun `crear participantes queda reservado a administradores y organizadores`() {
        val rule = endpoints.single { it.name == "registrarParticipante" }.getAnnotation(PreAuthorize::class.java).value
        assertFalse(rule.contains("ATTENDANCE_STAFF") || rule.contains("REFRESHMENT_STAFF"), rule)
    }
}
