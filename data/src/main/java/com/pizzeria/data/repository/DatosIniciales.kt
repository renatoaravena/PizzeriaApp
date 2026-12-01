package com.pizzeria.data.repository

import com.pizzeria.data.model.Bebida
import com.pizzeria.data.model.Cliente
import com.pizzeria.data.model.Extra
import com.pizzeria.data.model.Ingrediente
import com.pizzeria.data.model.Pedido
import com.pizzeria.data.model.Pedido.EstadoPedido
import com.pizzeria.data.model.Pizza
import com.pizzeria.data.model.Producto
import com.pizzeria.data.model.Repartidor
import java.time.LocalDate

// mismos datos de prueba que tenía la versión de consola
internal object DatosIniciales {

    fun inventario(): Map<String, Int> = linkedMapOf(
        "Masa" to 12,
        "Salsa de tomate" to 12,
        "Queso mozzarella" to 20,
        "Pepperoni" to 8,
        "Jamón" to 6,
        "Piña" to 4,
        "Champiñones" to 5,
        "Aceitunas" to 5,
        "Coca-Cola" to 10,
        "Agua mineral" to 10
    )

    fun menu(): List<Producto> {
        val masa = Ingrediente("Masa", 1)
        val salsa = Ingrediente("Salsa de tomate", 1)
        return listOf(
            Pizza("Pepperoni", 8990.0, listOf(masa, salsa, Ingrediente("Queso mozzarella", 2), Ingrediente("Pepperoni", 2))),
            Pizza(
                "Hawaiana", 9490.0,
                listOf(masa, salsa, Ingrediente("Queso mozzarella", 2), Ingrediente("Jamón", 1), Ingrediente("Piña", 1))
            ),
            Pizza(
                "Vegetariana", 8490.0,
                listOf(masa, salsa, Ingrediente("Queso mozzarella", 1), Ingrediente("Champiñones", 1), Ingrediente("Aceitunas", 1))
            ),
            Bebida("Coca-Cola", 1800.0, listOf(Ingrediente("Coca-Cola", 1))),
            Bebida("Agua mineral", 1200.0, listOf(Ingrediente("Agua mineral", 1))),
            Extra("Queso extra", 1000.0, listOf(Ingrediente("Queso mozzarella", 1))),
            Extra("Pepperoni extra", 1500.0, listOf(Ingrediente("Pepperoni", 1)))
        )
    }

    fun repartidores(): List<Repartidor> = listOf(
        Repartidor("Juan Pérez", "+56 9 1111 1111", "juan.perez@pizzeria.cl", 2.5),
        Repartidor("María González", "+56 9 2222 2222", "maria.gonzalez@pizzeria.cl", 1.2),
        Repartidor("Pedro Soto", "+56 9 3333 3333", "pedro.soto@pizzeria.cl", 4.0)
    )

    fun clientes(): List<Cliente> = listOf(
        Cliente("Camila Rojas", "+56 9 1234 5678", "camila.rojas@correo.cl", Cliente.DIRECCION_RETIRO),
        Cliente("Diego Fuentes", "+56 9 2345 6789", "diego.fuentes@correo.cl", "Av. Los Leones 123"),
        Cliente("Valentina Soto", "+56 9 3456 7890", "valentina.soto@correo.cl", Cliente.DIRECCION_RETIRO)
    )

    // pedidos que ya existen al abrir la app
    fun pedidos(menu: List<Producto>, clientes: List<Cliente>, repartidores: List<Repartidor>): List<Pedido> {
        fun producto(nombre: String) = menu.first { it.nombre == nombre }
        fun cliente(correo: String) = clientes.first { it.correo == correo }

        val camila = cliente("camila.rojas@correo.cl")
        val diego = cliente("diego.fuentes@correo.cl")
        val valentina = cliente("valentina.soto@correo.cl")

        val pedido1 = Pedido(1001, camila, listOf(producto("Pepperoni"), producto("Pepperoni")), fecha = LocalDate.of(2026, 11, 3))
        pedido1.cambiarEstado(EstadoPedido.LISTO)

        val pedido2 = Pedido(
            1002, diego, listOf(producto("Hawaiana"), producto("Vegetariana"), producto("Coca-Cola")),
            "Sin cebolla", LocalDate.of(2026, 11, 4)
        )
        repartidores.find { it.nombre == "Pedro Soto" }?.entregarPedido(pedido2)

        // pedido de octubre, queda fuera de la promoción
        val pedido3 = Pedido(1003, valentina, listOf(producto("Vegetariana")), fecha = LocalDate.of(2026, 10, 20))

        val pedido4 = Pedido(
            1004, camila, listOf(producto("Hawaiana"), producto("Vegetariana"), producto("Agua mineral")),
            fecha = LocalDate.of(2026, 11, 5)
        )
        pedido4.cambiarEstado(EstadoPedido.LISTO)

        return listOf(pedido1, pedido2, pedido3, pedido4)
    }
}
