package com.pizzeria.app.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.pizzeria.app.PizzeriaApplication
import com.pizzeria.app.util.Notificaciones
import java.util.concurrent.TimeUnit

// Sincronización periódica con Wi-Fi (red sin costo). WorkManager la ejecuta aunque Android
// haya cerrado el proceso de la app o el teléfono se haya reiniciado.
class SincronizacionWorker(context: Context, parametros: WorkerParameters) : CoroutineWorker(context, parametros) {

    override suspend fun doWork(): Result {
        val activos = (applicationContext as PizzeriaApplication).repositorio.sincronizar()
        Notificaciones.mostrar(
            applicationContext, Notificaciones.ID_SINCRONIZACION, Notificaciones.CANAL_CONEXION,
            "Pedidos sincronizados", "Se sincronizaron $activos pedidos activos por Wi-Fi.",
            registrar = false
        )
        return Result.success()
    }

    companion object {
        private const val NOMBRE = "sincronizacion_wifi"

        fun programar(context: Context) {
            val soloWifi = Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build()
            val solicitud = PeriodicWorkRequestBuilder<SincronizacionWorker>(15, TimeUnit.MINUTES)
                .setConstraints(soloWifi)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(NOMBRE, ExistingPeriodicWorkPolicy.KEEP, solicitud)
        }
    }
}
