package com.pizzeria.app.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.pizzeria.app.PizzeriaApplication
import com.pizzeria.app.util.Notificaciones
import com.pizzeria.app.worker.SeguimientoWorker
import com.pizzeria.data.model.TipoActividad
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

// Started Service en primer plano (tipo dataSync, sin el límite de pocos minutos de shortService):
// sigue cada pedido en camino y avisa cuando sale, cuando está por llegar y cuando llega.
class SeguimientoPedidoService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val enSeguimiento = mutableSetOf<Int>()
    private val repo by lazy { (application as PizzeriaApplication).repositorio }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val pedidoId = intent?.getIntExtra(EXTRA_PEDIDO_ID, -1) ?: -1
        val esNuevo = pedidoId != -1 && enSeguimiento.add(pedidoId)
        iniciarPrimerPlano()

        if (esNuevo) scope.launch { seguir(pedidoId) }
        else if (enSeguimiento.isEmpty()) detener()
        return START_NOT_STICKY
    }

    private suspend fun seguir(pedidoId: Int) {
        try {
            RutaEntrega.seguir(this, repo, pedidoId)
        } catch (e: IllegalStateException) {
            Log.e(TAG, "Falló el seguimiento del pedido $pedidoId", e)
            SeguimientoWorker.encolar(this, pedidoId)
        } finally {
            enSeguimiento.remove(pedidoId)
            if (enSeguimiento.isEmpty()) detener() else iniciarPrimerPlano()
        }
    }

    private fun iniciarPrimerPlano() {
        val notificacion = Notificaciones.construir(
            this, Notificaciones.CANAL_SEGUIMIENTO,
            "Seguimiento de entregas",
            "Pedidos en ruta: ${enSeguimiento.size}"
        )
        val tipo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0
        ServiceCompat.startForeground(this, Notificaciones.ID_SERVICIO, notificacion, tipo)
    }

    private fun detener() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    // si Android agota el tiempo del servicio, las entregas pendientes pasan a WorkManager
    override fun onTimeout(startId: Int, fgsType: Int) {
        enSeguimiento.forEach { SeguimientoWorker.encolar(this, it) }
        enSeguimiento.clear()
        detener()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "SeguimientoPedido"
        const val EXTRA_PEDIDO_ID = "pedido_id"
        const val TIEMPO_ENTREGA_MS = RutaEntrega.DURACION_MS

        // Android no deja iniciar un servicio en primer plano desde segundo plano:
        // en ese caso sigue WorkManager y se avisa al usuario
        fun iniciar(context: Context, pedidoId: Int): Boolean {
            val intent = Intent(context, SeguimientoPedidoService::class.java).putExtra(EXTRA_PEDIDO_ID, pedidoId)
            return try {
                ContextCompat.startForegroundService(context, intent)
                true
            } catch (e: IllegalStateException) {
                Log.w(TAG, "Seguimiento del pedido $pedidoId derivado a WorkManager", e)
                SeguimientoWorker.encolar(context, pedidoId)
                (context.applicationContext as? PizzeriaApplication)?.repositorio?.registrarActividad(
                    TipoActividad.NOTIFICACION, "El seguimiento del pedido N°$pedidoId continúa en segundo plano", pedidoId
                )
                Notificaciones.mostrar(
                    context, pedidoId, Notificaciones.CANAL_PEDIDOS,
                    "Pedido N°$pedidoId en camino",
                    "La app está en segundo plano: el seguimiento continúa y recibirás los avisos de la entrega.",
                    pedidoId, registrar = false
                )
                false
            }
        }
    }
}
