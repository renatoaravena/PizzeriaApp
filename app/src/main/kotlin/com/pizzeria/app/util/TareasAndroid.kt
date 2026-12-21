package com.pizzeria.app.util

import android.content.Context
import com.pizzeria.app.PizzeriaApplication
import com.pizzeria.app.service.SeguimientoPedidoService
import com.pizzeria.app.viewmodel.TareasSegundoPlano
import com.pizzeria.app.worker.RecordatorioWorker
import com.pizzeria.data.logic.PERIODO_PROMOCION
import com.pizzeria.data.logic.TASA_PROMOCION
import com.pizzeria.data.model.Pedido.EstadoPedido
import com.pizzeria.data.repository.VIGENCIA_CODIGO_MS
import com.pizzeria.utils.formatearFecha
import com.pizzeria.utils.formatearPorcentaje
import java.time.LocalDateTime

class TareasAndroid(private val context: Context) : TareasSegundoPlano {

    override fun seguirEntrega(pedidoId: Int) {
        SeguimientoPedidoService.iniciar(context, pedidoId)
    }

    override fun avisarEstado(pedidoId: Int) {
        val pedido = (context.applicationContext as PizzeriaApplication).repositorio.buscarPedido(pedidoId) ?: return
        val nombre = pedido.cliente.nombre.substringBefore(' ')
        val (titulo, texto) = when (pedido.estado) {
            EstadoPedido.EN_PREPARACION -> "Pedido N°$pedidoId recibido" to "$nombre, estamos preparando tu pedido. ${pedido.entrega.descripcion}."
            EstadoPedido.LISTO -> "Pedido N°$pedidoId listo para retirar" to "$nombre, tu pedido te espera en el local."
            EstadoPedido.ENTREGADO -> "Pedido N°$pedidoId entregado" to "Gracias por preferirnos, $nombre."
            EstadoPedido.CANCELADO -> "Pedido N°$pedidoId cancelado" to "$nombre, tu pedido fue cancelado. Si tienes dudas, llámanos."
            // la salida a reparto la avisa el seguimiento de la entrega
            EstadoPedido.EN_CAMINO -> return
        }
        Notificaciones.mostrar(context, pedidoId, Notificaciones.CANAL_PEDIDOS, titulo, texto, pedidoId)
    }

    override fun programarRecordatorios(pedidoId: Int, recordatorio: LocalDateTime?) {
        if (recordatorio != null) {
            RecordatorioWorker.programar(context, pedidoId, RecordatorioWorker.Tipo.PROGRAMADO, recordatorio)
        } else {
            val limite = LocalDateTime.now().plusMinutes(RecordatorioWorker.MINUTOS_DEMORA)
            RecordatorioWorker.programar(context, pedidoId, RecordatorioWorker.Tipo.DEMORADO, limite)
        }
    }

    override fun alertarStockBajo(ingredientes: List<String>) {
        Notificaciones.mostrar(
            context, Notificaciones.ID_STOCK, Notificaciones.CANAL_ALERTAS,
            "Stock bajo",
            "Quedan pocas unidades de: ${ingredientes.joinToString(", ")}. Reabastece desde Productos."
        )
    }

    override fun anunciarPromocion(nombre: String) {
        Notificaciones.mostrar(
            context, Notificaciones.ID_PROMOCION, Notificaciones.CANAL_PROMOCIONES,
            "$nombre, tenemos una promoción para ti",
            "${formatearPorcentaje(TASA_PROMOCION)} de descuento en pizzas y bebidas hasta el ${formatearFecha(PERIODO_PROMOCION.endInclusive)}."
        )
    }

    override fun enviarCodigo(correo: String, codigo: String): Boolean =
        Notificaciones.mostrar(
            context, Notificaciones.ID_CODIGO, Notificaciones.CANAL_SEGURIDAD,
            "Código de verificación: $codigo",
            "Úsalo para crear una nueva contraseña de $correo. Vence en ${VIGENCIA_CODIGO_MS / 60_000} minutos.",
            registrar = false
        )
}
