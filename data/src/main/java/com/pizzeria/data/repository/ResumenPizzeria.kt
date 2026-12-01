package com.pizzeria.data.repository

import com.pizzeria.data.model.Cliente
import com.pizzeria.data.model.Pedido

// datos que se muestran en la pantalla de inicio
data class ResumenPizzeria(
    val totalClientes: Int,
    val totalPedidos: Int,
    val ultimoCliente: String?,
    val totalVendido: Double,
    val pedidosPendientes: Int,
    val pedidosCompletados: Int,
    val repartidoresDisponibles: Int,
    val ingredientesBajoStock: List<String>,
    val promocionVigente: Boolean
) {
    // mensaje de resumen que pide la semana 5
    val mensaje: String
        get() = "Hay $totalClientes clientes registrados y $totalPedidos pedidos realizados. " +
                "El último cliente registrado es ${ultimoCliente ?: "—"}."

    companion object {
        val VACIO = ResumenPizzeria(0, 0, null, 0.0, 0, 0, 0, emptyList(), false)
    }
}

// esNuevo es false si el cliente ya estaba registrado
data class RegistroCliente(val cliente: Cliente, val esNuevo: Boolean)

// pedido confirmado y el texto de quién lo entrega
data class PedidoConfirmado(val pedido: Pedido, val mensajeEntrega: String)
