package com.pizzeria.data.repository

import com.pizzeria.data.model.Cliente
import com.pizzeria.data.model.Pedido
import java.time.LocalDateTime

data class ResumenPizzeria(
    val totalClientes: Int,
    val totalPedidos: Int,
    val ultimoCliente: String?,
    val totalVendido: Double,
    val pedidosPendientes: Int,
    val pedidosEnCamino: Int,
    val repartidoresDisponibles: Int,
    val ingredientesBajoStock: List<String>,
    val promocionVigente: Boolean,
    val ultimaSincronizacion: LocalDateTime?
) {
    val mensaje: String
        get() = "Hay $totalClientes clientes registrados y $totalPedidos pedidos realizados. " +
                "El último cliente registrado es ${ultimoCliente ?: "-"}."
}

data class DatosCliente(
    val nombre: String,
    val telefono: String,
    val correo: String,
    val direccion: String = "",
    val preferencias: String = ""
)

// esNuevo es false si el cliente ya estaba registrado
data class RegistroCliente(val cliente: Cliente, val esNuevo: Boolean)

data class PedidoConfirmado(val pedido: Pedido, val mensajeEntrega: String)
