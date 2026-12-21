package com.pizzeria.data.repository

import com.pizzeria.data.model.Actividad
import com.pizzeria.data.model.Bebida
import com.pizzeria.data.model.Cliente
import com.pizzeria.data.model.Extra
import com.pizzeria.data.model.Ingrediente
import com.pizzeria.data.model.Pedido
import com.pizzeria.data.model.Pedido.EstadoPedido
import com.pizzeria.data.model.Pizza
import com.pizzeria.data.model.PreferenciaEntrega
import com.pizzeria.data.model.Producto
import com.pizzeria.data.model.Repartidor
import com.pizzeria.data.model.Rol
import com.pizzeria.data.model.Tamano
import com.pizzeria.data.model.TipoActividad
import com.pizzeria.data.model.TipoEntrega
import java.time.LocalDate
import java.time.LocalTime

// datos con los que parte la app
internal object DatosIniciales {

    const val AUTOR_SISTEMA = "Sistema"

    data class CuentaInicial(val correo: String, val nombre: String, val rol: Rol, val clienteId: Int?, val contrasena: String?)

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
        Cliente(1, "Camila Rojas", "+56 9 1234 5678", "camila.rojas@correo.cl", Cliente.DIRECCION_RETIRO, "Prefiere masa delgada"),
        Cliente(2, "Diego Fuentes", "+56 9 2345 6789", "diego.fuentes@correo.cl", "Av. Los Leones 123", "Sin cebolla, paga con tarjeta"),
        Cliente(3, "Valentina Soto", "+56 9 3456 7890", "valentina.soto@correo.cl", Cliente.DIRECCION_RETIRO)
    )

    // Valentina no tiene contraseña: la crea con la recuperación de contraseña
    fun cuentas(): List<CuentaInicial> = listOf(
        CuentaInicial("admin@pizzeria.cl", "Administración", Rol.PERSONAL, null, "Pizza2026"),
        CuentaInicial("caja@pizzeria.cl", "Caja", Rol.PERSONAL, null, "Caja2026"),
        CuentaInicial("camila.rojas@correo.cl", "Camila Rojas", Rol.CLIENTE, 1, "Cliente2026"),
        CuentaInicial("diego.fuentes@correo.cl", "Diego Fuentes", Rol.CLIENTE, 2, "Cliente2026")
    )

    fun pedidos(menu: List<Producto>, clientes: List<Cliente>, repartidores: List<Repartidor>): List<Pedido> {
        fun producto(nombre: String) = menu.first { it.nombre == nombre }
        fun pizza(nombre: String, tamano: Tamano) = (producto(nombre) as Pizza).conTamano(tamano)
        fun cliente(id: Int) = clientes.first { it.id == id }

        val camila = cliente(1)
        val diego = cliente(2)
        val valentina = cliente(3)

        val pedido1 = Pedido(
            1001, camila, listOf(pizza("Pepperoni", Tamano.MEDIANA), pizza("Pepperoni", Tamano.MEDIANA)),
            fecha = LocalDate.of(2026, 11, 3)
        )
        pedido1.cambiarEstado(EstadoPedido.LISTO)

        val pedido2 = Pedido(
            1002, diego, listOf(pizza("Hawaiana", Tamano.FAMILIAR), pizza("Vegetariana", Tamano.MEDIANA), producto("Coca-Cola")),
            "Sin cebolla", LocalDate.of(2026, 11, 4),
            PreferenciaEntrega(TipoEntrega.DOMICILIO, indicaciones = "Departamento 502, tocar el timbre")
        )
        repartidores.first { it.nombre == "Pedro Soto" }.entregarPedido(pedido2)

        // pedido de octubre, queda fuera de la promoción
        val pedido3 = Pedido(1003, valentina, listOf(pizza("Vegetariana", Tamano.PERSONAL)), fecha = LocalDate.of(2026, 10, 20))

        val pedido4 = Pedido(
            1004, camila, listOf(pizza("Hawaiana", Tamano.MEDIANA), pizza("Vegetariana", Tamano.MEDIANA), producto("Agua mineral")),
            fecha = LocalDate.of(2026, 11, 5)
        )
        pedido4.cambiarEstado(EstadoPedido.LISTO)

        return listOf(pedido1, pedido2, pedido3, pedido4)
    }

    // historial que corresponde a los pedidos de ejemplo
    fun actividades(pedidos: List<Pedido>): List<Actividad> {
        val lista = mutableListOf<Actividad>()
        pedidos.forEach { pedido ->
            val creado = pedido.fecha.atTime(LocalTime.of(13, 0).plusMinutes(pedido.id % 100 * 7L))
            lista += Actividad(
                lista.size + 1, creado, TipoActividad.PEDIDO_CREADO,
                "Pedido N°${pedido.id} creado para ${pedido.cliente.nombre}", AUTOR_SISTEMA, pedido.id, pedido.cliente.id
            )
            if (pedido.estado != EstadoPedido.EN_PREPARACION) {
                lista += Actividad(
                    lista.size + 1, creado.plusMinutes(18), TipoActividad.CAMBIO_ESTADO,
                    "Pedido N°${pedido.id}: ${pedido.estado.descripcion}", AUTOR_SISTEMA, pedido.id, pedido.cliente.id
                )
            }
        }
        return lista
    }
}
