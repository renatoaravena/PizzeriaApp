package com.pizzeria.data.model

import java.time.LocalDateTime

enum class TipoActividad(val descripcion: String) {
    PEDIDO_CREADO("Pedido creado"),
    PEDIDO_ACTUALIZADO("Pedido actualizado"),
    CAMBIO_ESTADO("Cambio de estado"),
    PEDIDO_ELIMINADO("Pedido eliminado"),
    CLIENTE("Clientes"),
    INVENTARIO("Inventario"),
    NOTA("Notas"),
    NOTIFICACION("Notificaciones"),
    SESION("Sesiones"),
    SINCRONIZACION("Sincronización")
}

// un registro del historial; solo las notas se pueden editar o borrar
data class Actividad(
    val id: Int,
    val fechaHora: LocalDateTime,
    val tipo: TipoActividad,
    val descripcion: String,
    val autor: String,
    val pedidoId: Int? = null,
    val clienteId: Int? = null,
    val editada: Boolean = false
) {
    val esNota: Boolean get() = tipo == TipoActividad.NOTA
}
