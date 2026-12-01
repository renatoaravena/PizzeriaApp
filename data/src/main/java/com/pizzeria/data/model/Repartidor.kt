package com.pizzeria.data.model

import com.pizzeria.data.model.Pedido.EstadoPedido

class Repartidor(
    nombre: String,
    telefono: String,
    correo: String,
    val distanciaKm: Double,          // distancia al local, sirve para elegir al más cercano
    var disponible: Boolean = true    // var porque cambia cuando sale a repartir
) : Usuario(nombre, telefono, correo) {

    // queda ocupado y el pedido pasa a En camino
    fun entregarPedido(pedido: Pedido): String {
        disponible = false
        pedido.asignarRepartidor(this)
        pedido.cambiarEstado(EstadoPedido.EN_CAMINO)
        return "$nombre sale a entregar el pedido N°${pedido.id} a ${pedido.cliente.direccion}."
    }

    // el pedido queda Entregado y el repartidor libre otra vez
    fun finalizarEntrega(pedido: Pedido) {
        pedido.cambiarEstado(EstadoPedido.ENTREGADO)
        disponible = true
    }

    override fun descripcion(): String {
        val estadoActual = if (disponible) "Disponible" else "En reparto"
        return "Repartidor: ${super.descripcion()} | A $distanciaKm km del local | $estadoActual"
    }
}
