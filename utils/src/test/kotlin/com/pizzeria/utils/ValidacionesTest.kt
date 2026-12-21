package com.pizzeria.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidacionesTest {

    @Test
    fun `telefono local de 9 digitos se formatea con codigo de pais`() {
        assertEquals("+56 9 1234 5678", formatearTelefono("912345678"))
    }

    @Test
    fun `telefono con simbolos se normaliza`() {
        assertEquals("+56 9 2345 6789", formatearTelefono("+56 (923) 456-789"))
    }

    @Test
    fun `telefono invalido retorna null`() {
        assertNull(formatearTelefono("12345"))
        assertNull(formatearTelefono("+56 8 1234 5678"))
        assertNull(formatearTelefono("abc"))
    }

    @Test
    fun `correo valido e invalido`() {
        assertTrue(esCorreoValido("camila.rojas@correo.cl"))
        assertFalse(esCorreoValido("camila.rojas@"))
        assertFalse(esCorreoValido("sin-arroba.cl"))
    }

    @Test
    fun `nombre acepta tildes y rechaza numeros`() {
        assertTrue(esNombreValido("María Muñoz"))
        assertFalse(esNombreValido("Juan123"))
        assertFalse(esNombreValido("J"))
    }

    @Test
    fun `mensajes de error de formulario`() {
        assertNull(errorNombre("Camila"))
        assertEquals("El nombre es obligatorio.", errorNombre("  "))
        assertNull(errorCorreo("a@b.cl"))
        assertNull(errorTelefono("912345678"))
    }

    @Test
    fun `formato de pesos chilenos`() {
        assertEquals("\$8.990", formatearPesos(8990.0))
        assertEquals("\$12.345.678", formatearPesos(12345678.0))
    }

    @Test
    fun `ejecutarSeguro convierte excepciones en Error`() {
        val error = ejecutarSeguro { require(false) { "fallo" } }
        assertEquals(Resultado.Error("fallo"), error)
        assertEquals(Resultado.Exito(3), ejecutarSeguro { 1 + 2 })
    }
}
