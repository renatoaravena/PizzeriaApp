package com.pizzeria.app.viewmodel

import java.time.LocalDateTime

// Los ViewModels piden trabajo en segundo plano sin conocer Services, Workers ni notificaciones
// (en las pruebas se usa una implementación falsa)
interface TareasSegundoPlano {
    fun seguirEntrega(pedidoId: Int)

    // avisa al cliente el estado actual del pedido (recibido, listo, retirado, entregado o cancelado)
    fun avisarEstado(pedidoId: Int)

    // recordatorio = momento del aviso de una entrega programada, null si es lo antes posible
    fun programarRecordatorios(pedidoId: Int, recordatorio: LocalDateTime?)

    fun alertarStockBajo(ingredientes: List<String>)

    fun anunciarPromocion(nombre: String)

    // simula el correo con el código; false si no se pudo mostrar la notificación
    fun enviarCodigo(correo: String, codigo: String): Boolean
}
