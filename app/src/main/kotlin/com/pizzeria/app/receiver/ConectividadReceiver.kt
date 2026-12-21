package com.pizzeria.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import androidx.core.content.ContextCompat
import com.pizzeria.app.PizzeriaApplication
import com.pizzeria.app.util.Notificaciones

// Escucha los cambios de red mientras la app está abierta y sincroniza apenas hay Wi-Fi.
// Desde Android 7 estos eventos no llegan a receivers del manifest, por eso el IntentFilter se registra en código.
// Si Android cierra el proceso, la sincronización la mantiene SincronizacionWorker.
class ConectividadReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACCIONES || isInitialStickyBroadcast) return

        val wifiAhora = hayWifi(context)
        val recienConectado = wifiAhora && !conectadoAWifi
        conectadoAWifi = wifiAhora
        if (!recienConectado) return

        val activos = (context.applicationContext as PizzeriaApplication).repositorio.sincronizar()
        Notificaciones.mostrar(
            context, Notificaciones.ID_SINCRONIZACION, Notificaciones.CANAL_CONEXION,
            "Conectado a Wi-Fi",
            "Se sincronizaron $activos pedidos activos.",
            registrar = false
        )
    }

    companion object {
        @Suppress("DEPRECATION")
        private val ACCIONES = listOf(ConnectivityManager.CONNECTIVITY_ACTION, WifiManager.NETWORK_STATE_CHANGED_ACTION)

        // estado anterior, para avisar solo cuando se pasa de "sin Wi-Fi" a "con Wi-Fi"
        @Volatile
        internal var conectadoAWifi = false

        fun registrar(context: Context) {
            conectadoAWifi = hayWifi(context)
            val filtro = IntentFilter().apply { ACCIONES.forEach(::addAction) }
            ContextCompat.registerReceiver(context, ConectividadReceiver(), filtro, ContextCompat.RECEIVER_NOT_EXPORTED)
        }

        fun hayWifi(context: Context): Boolean {
            val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
            val capacidades = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
            return capacidades.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        }
    }
}
