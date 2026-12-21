package com.pizzeria.app.service

import android.content.Context
import com.pizzeria.app.util.Notificaciones
import com.pizzeria.data.model.Pedido.EstadoPedido
import com.pizzeria.data.repository.PizzeriaRepository
import com.pizzeria.utils.Resultado
import kotlinx.coroutines.delay

// Recorrido simulado del repartidor. Lo usan el Service y, si Android no deja iniciarlo, el Worker.
object RutaEntrega {

    const val DURACION_MS = 30_000L
    private const val PASO_MS = 1_000L
    private const val UMBRAL_CERCANO = 0.75f

    suspend fun seguir(context: Context, repo: PizzeriaRepository, pedidoId: Int, duracionMs: Long = DURACION_MS) {
        val pedido = repo.buscarPedido(pedidoId) ?: return
        if (pedido.estado != EstadoPedido.EN_CAMINO) return
        val direccion = pedido.cliente.direccion

        Notificaciones.mostrar(
            context, pedidoId, Notificaciones.CANAL_PEDIDOS,
            "Pedido N°$pedidoId en camino",
            "${pedido.repartidor?.nombre ?: "Un repartidor"} va hacia $direccion.",
            pedidoId
        )

        val inicio = System.currentTimeMillis()
        var avisoCercano = false
        var entregadoPorRuta = false
        while (repo.buscarPedido(pedidoId)?.estado == EstadoPedido.EN_CAMINO) {
            val progreso = ((System.currentTimeMillis() - inicio).toFloat() / duracionMs).coerceAtMost(1f)
            repo.actualizarProgreso(pedidoId, progreso)

            if (!avisoCercano && progreso >= UMBRAL_CERCANO) {
                avisoCercano = true
                Notificaciones.mostrar(
                    context, pedidoId, Notificaciones.CANAL_PEDIDOS,
                    "Pedido N°$pedidoId por llegar",
                    "El repartidor está a pocos minutos de $direccion.",
                    pedidoId
                )
            }
            if (progreso >= 1f) {
                entregadoPorRuta = repo.avanzarEstado(pedidoId, automatico = true) is Resultado.Exito
                break
            }
            delay(PASO_MS)
        }

        // si el personal la marcó a mano, el aviso lo envía el ViewModel
        if (entregadoPorRuta) {
            Notificaciones.mostrar(
                context, pedidoId, Notificaciones.CANAL_PEDIDOS,
                "Pedido N°$pedidoId entregado",
                "El pedido llegó a $direccion. Gracias por preferirnos.",
                pedidoId
            )
        }
    }
}
