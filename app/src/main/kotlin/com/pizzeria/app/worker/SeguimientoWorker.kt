package com.pizzeria.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.pizzeria.app.PizzeriaApplication
import com.pizzeria.app.service.RutaEntrega
import com.pizzeria.app.util.Notificaciones

// Respaldo del Service: WorkManager sí puede ejecutar el seguimiento cuando la app está en segundo plano
class SeguimientoWorker(context: Context, parametros: WorkerParameters) : CoroutineWorker(context, parametros) {

    override suspend fun doWork(): Result {
        val pedidoId = inputData.getInt(PEDIDO_ID, -1)
        if (pedidoId == -1) return Result.failure()
        val repo = (applicationContext as PizzeriaApplication).repositorio
        RutaEntrega.seguir(applicationContext, repo, pedidoId)
        return Result.success()
    }

    // en Android 11 o anterior el trabajo urgente corre como servicio en primer plano
    override suspend fun getForegroundInfo(): ForegroundInfo = ForegroundInfo(
        Notificaciones.ID_SERVICIO,
        Notificaciones.construir(applicationContext, Notificaciones.CANAL_SEGUIMIENTO, "Seguimiento de entregas", "Pedido en ruta")
    )

    companion object {
        private const val PEDIDO_ID = "pedido_id"

        fun datos(pedidoId: Int) = workDataOf(PEDIDO_ID to pedidoId)

        fun encolar(context: Context, pedidoId: Int) {
            val solicitud = OneTimeWorkRequestBuilder<SeguimientoWorker>()
                .setInputData(datos(pedidoId))
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork("seguimiento_$pedidoId", ExistingWorkPolicy.KEEP, solicitud)
        }
    }
}
