package com.pizzeria.data

import com.pizzeria.data.logic.calcularIngredientesDelPedido
import com.pizzeria.data.logic.calcularTotalPedido
import com.pizzeria.data.logic.esPromocionable
import com.pizzeria.data.logic.prepararLote
import com.pizzeria.data.logic.verificarDisponibilidad
import com.pizzeria.data.model.Bebida
import com.pizzeria.data.model.Extra
import com.pizzeria.data.model.Ingrediente
import com.pizzeria.data.model.Pizza
import com.pizzeria.data.model.Tamano
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CalculosTest {

    private val pepperoni = Pizza("Pepperoni", 8990.0, listOf(Ingrediente("Masa", 1), Ingrediente("Pepperoni", 2)))
    private val vegetariana = Pizza("Vegetariana", 8490.0, listOf(Ingrediente("Masa", 1)))
    private val bebida = Bebida("Coca-Cola", 1800.0, listOf(Ingrediente("Coca-Cola", 1)))
    private val quesoExtra = Extra("Queso extra", 1000.0, listOf(Ingrediente("Queso mozzarella", 1)))

    private val enPromocion = LocalDate.of(2026, 11, 10)
    private val fueraDePromocion = LocalDate.of(2026, 10, 20)

    @Test
    fun `mas de 3 pizzas en promocion aplica ambos descuentos e IVA`() {
        val totales = calcularTotalPedido(List(4) { pepperoni }, enPromocion)
        assertEquals(35960.0, totales.subtotal, 0.0)
        assertEquals(3596.0, totales.descuentoCantidad, 0.0)
        assertEquals(5394.0, totales.descuentoPromocion, 0.0)
        assertEquals(5124.0, totales.impuestos, 0.0)
        assertEquals(32094.0, totales.total, 0.0)
    }

    @Test
    fun `fuera de promocion solo se suma el IVA`() {
        val totales = calcularTotalPedido(listOf(vegetariana), fueraDePromocion)
        assertEquals(0.0, totales.descuento, 0.0)
        assertEquals(10103.0, totales.total, 0.0)
    }

    @Test
    fun `el tamano cambia el precio redondeado a decenas`() {
        assertEquals(6740.0, pepperoni.conTamano(Tamano.PERSONAL).precio, 0.0)
        assertEquals(8990.0, pepperoni.precio, 0.0)
        assertEquals(12140.0, pepperoni.conTamano(Tamano.FAMILIAR).precio, 0.0)
        assertEquals("Pepperoni Familiar", pepperoni.conTamano(Tamano.FAMILIAR).nombreCompleto)
    }

    @Test
    fun `la misma pizza en otro tamano es otro producto`() {
        assertNotEquals(pepperoni, pepperoni.conTamano(Tamano.FAMILIAR))
        assertEquals(pepperoni, pepperoni.conTamano(Tamano.MEDIANA))
    }

    @Test
    fun `los extras no son promocionables`() {
        assertTrue(esPromocionable(pepperoni))
        assertTrue(esPromocionable(bebida))
        assertFalse(esPromocionable(quesoExtra))
        assertEquals(0.0, calcularTotalPedido(listOf(quesoExtra), enPromocion).descuentoPromocion, 0.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `pedido vacio lanza error`() {
        calcularTotalPedido(emptyList(), enPromocion)
    }

    @Test
    fun `ingredientes del pedido se suman por producto`() {
        val necesarios = calcularIngredientesDelPedido(listOf(pepperoni, pepperoni, vegetariana))
        assertEquals(3, necesarios["Masa"])
        assertEquals(4, necesarios["Pepperoni"])
    }

    @Test
    fun `verificar disponibilidad detecta faltantes`() {
        val estados = verificarDisponibilidad(mapOf("Masa" to 5, "Pepperoni" to 1), mapOf("Masa" to 2, "Pepperoni" to 4))
        val pepperoniEstado = estados.first { it.nombre == "Pepperoni" }
        assertFalse(pepperoniEstado.suficiente)
        assertEquals(3, pepperoniEstado.falta)
        assertTrue(estados.first { it.nombre == "Masa" }.suficiente)
    }

    @Test(expected = IllegalStateException::class)
    fun `preparar lote sin stock lanza error`() {
        prepararLote(mutableMapOf("Masa" to 0), listOf(Ingrediente("Masa", 1)), 1)
    }
}
