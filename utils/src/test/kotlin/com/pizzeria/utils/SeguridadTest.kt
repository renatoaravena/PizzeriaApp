package com.pizzeria.utils

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeguridadTest {

    @Test
    fun `el mismo texto y sal generan el mismo hash`() {
        val sal = generarSal()
        assertArrayEquals(hashContrasena("Pizza2026", sal), hashContrasena("Pizza2026", sal))
    }

    @Test
    fun `sales distintas generan hashes distintos`() {
        assertFalse(hashContrasena("Pizza2026", generarSal()).contentEquals(hashContrasena("Pizza2026", generarSal())))
    }

    @Test
    fun `la comparacion acepta la clave correcta y rechaza otra`() {
        val sal = generarSal()
        val hash = hashContrasena("Pizza2026", sal)
        assertTrue(contrasenaCoincide("Pizza2026", sal, hash))
        assertFalse(contrasenaCoincide("pizza2026", sal, hash))
    }

    @Test
    fun `codigo de verificacion de 6 digitos`() {
        repeat(50) {
            val codigo = generarCodigoVerificacion()
            assertEquals(6, codigo.length)
            assertTrue(codigo.all { it.isDigit() })
        }
    }

    @Test
    fun `reglas de la contrasena`() {
        assertEquals("La contraseña es obligatoria.", errorContrasena(" "))
        assertEquals("Debe tener al menos 8 caracteres.", errorContrasena("abc12"))
        assertEquals("Debe combinar letras y números.", errorContrasena("solamenteletras"))
        assertNull(errorContrasena("Pizza2026"))
    }
}
