package com.ucsm.conecta.ucsmconecta.credentialmail.application

import kotlin.test.Test
import kotlin.test.assertEquals

class CredentialMailAllocatorTest {

    @Test
    fun `agota la cuota del primer proveedor antes de pasar al siguiente`() {
        val result = CredentialMailAllocator.assign(5, listOf("brevo" to 3, "mailjet" to 2))
        assertEquals(listOf("brevo", "brevo", "brevo", "mailjet", "mailjet"), result)
    }

    @Test
    fun `si caben todos no usa al segundo`() {
        assertEquals(listOf("brevo", "brevo"), CredentialMailAllocator.assign(2, listOf("brevo" to 300, "mailjet" to 200)))
    }

    @Test
    fun `sin cuota suficiente asigna solo hasta donde alcanza`() {
        assertEquals(3, CredentialMailAllocator.assign(10, listOf("brevo" to 2, "mailjet" to 1)).size)
    }

    @Test
    fun `cuota cero o negativa no asigna nada`() {
        assertEquals(emptyList(), CredentialMailAllocator.assign(4, listOf("brevo" to 0, "mailjet" to -5)))
    }
}
