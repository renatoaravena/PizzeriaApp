package com.pizzeria.data.model

import com.pizzeria.data.logic.TotalesPedido
import com.pizzeria.data.logic.calcularTotalPedido
import com.pizzeria.data.model.Producto.Categoria
import java.time.LocalDate

class Pedido(
    val id: Int,
    val cliente: Cliente,
    val productos: List<Producto>,
    notas: String? = null,
    val fecha: LocalDate = LocalDate.now(),
    entrega: PreferenciaEntrega = PreferenciaEntrega.para(cliente)
) {
    enum class EstadoPedido(val descripcion: String) {
        EN_PREPARACION("En preparación"),
        LISTO("Listo"),
        EN_CAMINO("En camino"),
        ENTREGADO("Entregado"),
        CANCELADO("Cancelado")
    }

    // private set: solo se cambian con los métodos de abajo
    var estado: EstadoPedido = EstadoPedido.EN_PREPARACION
        private set

    var repartidor: Repartidor? = null
        private set

    var notas: String? = notas
        private set

    var entrega: PreferenciaEntrega = entrega
        private set

    // avance del repartidor de 0 a 1, solo mientras va en camino
    var progresoEntrega: Float = 0f
        private set

    val esRetiro: Boolean
        get() = entrega.tipo == TipoEntrega.RETIRO

    // cuenta solo las pizzas, no bebidas ni extras
    val cantidadPizzas: Int
        get() = productos.count { it.categoria == Categoria.PIZZA }

    // completado = ya salió de cocina (no está en preparación)
    val estaCompletado: Boolean
        get() = estado != EstadoPedido.EN_PREPARACION

    val estaActivo: Boolean
        get() = estado != EstadoPedido.ENTREGADO && estado != EstadoPedido.CANCELADO

    // solo se cancela si todavía no sale del local
    val puedeCancelarse: Boolean
        get() = estado == EstadoPedido.EN_PREPARACION || estado == EstadoPedido.LISTO

    // notas y entrega se editan mientras se prepara
    val puedeEditarse: Boolean
        get() = estado == EstadoPedido.EN_PREPARACION

    // no se borra un pedido que ya salió de cocina y no ha terminado
    val puedeEliminarse: Boolean
        get() = estado == EstadoPedido.EN_PREPARACION || !estaActivo

    fun cambiarEstado(nuevoEstado: EstadoPedido) {
        estado = nuevoEstado
        if (nuevoEstado != EstadoPedido.EN_CAMINO) progresoEntrega = if (nuevoEstado == EstadoPedido.ENTREGADO) 1f else 0f
    }

    fun asignarRepartidor(nuevoRepartidor: Repartidor) {
        repartidor = nuevoRepartidor
    }

    internal fun actualizar(nuevasNotas: String?, nuevaEntrega: PreferenciaEntrega) {
        notas = nuevasNotas
        entrega = nuevaEntrega
    }

    internal fun registrarProgreso(valor: Float) {
        if (estado == EstadoPedido.EN_CAMINO) progresoEntrega = valor.coerceIn(0f, 1f)
    }

    fun calcularTotal(): TotalesPedido = calcularTotalPedido(productos, fecha)

    // Producto -> cantidad, para mostrar 2 x Pepperoni en vez de dos líneas
    fun productosAgrupados(): Map<Producto, Int> = productos.groupingBy { it }.eachCount()

    // pedido1 + pedido2, solo si son del mismo cliente
    operator fun plus(otro: Pedido): Pedido {
        require(cliente == otro.cliente) { "Solo se pueden combinar pedidos del mismo cliente." }
        val notasJuntas = listOfNotNull(notas, otro.notas).joinToString(" | ").ifEmpty { null }
        return Pedido(id, cliente, productos + otro.productos, notasJuntas, fecha, entrega)
    }

    // permite hacer val (cliente, productos, total) = pedido
    operator fun component1(): Cliente = cliente
    operator fun component2(): List<Producto> = productos
    operator fun component3(): Double = calcularTotal().total
}
