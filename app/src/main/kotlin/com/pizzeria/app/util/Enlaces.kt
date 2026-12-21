package com.pizzeria.app.util

// Enlace de confirmación de pedido, lo recibe el intent-filter de DetallePedidoActivity
object Enlaces {
    const val ESQUEMA = "pizzeria"
    const val HOST_PEDIDO = "pedido"

    fun pedido(id: Int) = "$ESQUEMA://$HOST_PEDIDO/$id"
}
