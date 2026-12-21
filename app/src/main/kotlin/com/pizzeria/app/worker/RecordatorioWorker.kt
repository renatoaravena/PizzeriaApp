package com.pizzeria.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.pizzeria.app.PizzeriaApplication
import com.pizzeria.app.util.Notificaciones
import com.pizzeria.data.model.Pedido.EstadoPedido
import com.pizzeria.utils.formatearHora
import java.time.Duration
import java.time.LocalDateTime

// Alertas con condición: se programan al crear o editar un pedido y, al cumplirse el plazo,
// solo avisan si la condición sigue vigente
class RecordatorioWorker(context: Context, parametros: WorkerParameters) : CoroutineWorker(context, parametros) {

    enum class Tipo { DEMORADO, PROGRAMADO }

    override suspend fun doWork(): Result {
        val pedidoId = inputData.getInt(PEDIDO_ID, -1)
        val tipo = inputData.getString(TIPO)?.let { runCatching { Tipo.valueOf(it) }.getOrNull() } ?: return Result.failure()
        val pedido = (applicationContext as PizzeriaApplication).repositorio.buscarPedido(pedidoId) ?: return Result.success()
        val horario = pedido.entrega.horario

        when (tipo) {
            Tipo.DEMORADO -> if (pedido.estado == EstadoPedido.EN_PREPARACION && horario == null) {
                Notificaciones.mostrar(
                    applicationContext, ID_RECORDATORIO + pedidoId, Notificaciones.CANAL_ALERTAS,
                    "Pedido N°$pedidoId demorado",
                    "Lleva más de $MINUTOS_DEMORA minutos en preparación. Revisa si hay repartidores libres.",
                    pedidoId
                )
            }
            Tipo.PROGRAMADO -> if (pedido.estaActivo && horario != null) {
                Notificaciones.mostrar(
                    applicationContext, ID_RECORDATORIO + pedidoId, Notificaciones.CANAL_ALERTAS,
                    "Entrega programada a las ${formatearHora(horario)}",
                    "El pedido N°$pedidoId de ${pedido.cliente.nombre} debe estar listo en pocos minutos.",
                    pedidoId
                )
            }
        }
        return Result.success()
    }

    companion object {
        const val MINUTOS_DEMORA = 10L
        private const val ID_RECORDATORIO = Notificaciones.ID_RECORDATORIO_BASE
        private const val PEDIDO_ID = "pedido_id"
        private const val TIPO = "tipo"

        fun datos(pedidoId: Int, tipo: Tipo) = workDataOf(PEDIDO_ID to pedidoId, TIPO to tipo.name)

        fun programar(context: Context, pedidoId: Int, tipo: Tipo, momento: LocalDateTime) {
            val espera = Duration.between(LocalDateTime.now(), momento).coerceAtLeast(Duration.ZERO)
            val solicitud = OneTimeWorkRequestBuilder<RecordatorioWorker>()
                .setInputData(datos(pedidoId, tipo))
                .setInitialDelay(espera)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork("recordatorio_${tipo}_$pedidoId", ExistingWorkPolicy.REPLACE, solicitud)
        }
    }
}
