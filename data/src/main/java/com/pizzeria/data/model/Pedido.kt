package com.pizzeria.data.model

import com.pizzeria.data.logic.TotalesPedido
import com.pizzeria.data.logic.calcularTotalPedido
import com.pizzeria.data.model.Producto.Categoria
import java.time.LocalDate

class Pedido(
    val id: Int,
    val cliente: Cliente,
    val productos: List<Producto>,
    val notas: String? = null,             // opcional, puede ser null
    val fecha: LocalDate = LocalDate.now() // fecha del pedido (por defecto, hoy)
) {
    enum class EstadoPedido(val descripcion: String) {
        EN_PREPARACION("En preparación"),
        LISTO("Listo"),
        EN_CAMINO("En camino"),
        ENTREGADO("Entregado")
    }

    // private set: solo se cambia con cambiarEstado()
    var estado: EstadoPedido = EstadoPedido.EN_PREPARACION
        private set

    var repartidor: Repartidor? = null
        private set

    // cuenta solo las pizzas, no bebidas ni extras
    val cantidadPizzas: Int
        get() = productos.count { it.categoria == Categoria.PIZZA }

    // completado = ya salió de cocina (no está en preparación)
    val estaCompletado: Boolean
        get() = estado != EstadoPedido.EN_PREPARACION

    fun cambiarEstado(nuevoEstado: EstadoPedido) {
        estado = nuevoEstado
    }

    fun asignarRepartidor(nuevoRepartidor: Repartidor) {
        repartidor = nuevoRepartidor
    }

    fun calcularTotal(): TotalesPedido = calcularTotalPedido(productos, fecha)

    // Producto -> cantidad, para mostrar 2 x Pepperoni en vez de dos líneas
    fun productosAgrupados(): Map<Producto, Int> = productos.groupingBy { it }.eachCount()

    // pedido1 + pedido2, solo si son del mismo cliente
    operator fun plus(otro: Pedido): Pedido {
        require(cliente == otro.cliente) { "Solo se pueden combinar pedidos del mismo cliente." }
        val notasJuntas = listOfNotNull(notas, otro.notas).joinToString(" | ").ifEmpty { null }
        return Pedido(id, cliente, productos + otro.productos, notasJuntas, fecha)
    }

    // permite hacer val (cliente, productos, total) = pedido
    operator fun component1(): Cliente = cliente
    operator fun component2(): List<Producto> = productos
    operator fun component3(): Double = calcularTotal().total
}
