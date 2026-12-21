package com.pizzeria.app.util

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.pizzeria.app.PizzeriaApplication
import com.pizzeria.app.R
import com.pizzeria.app.activity.DetallePedidoActivity
import com.pizzeria.app.activity.LoginActivity
import com.pizzeria.data.model.TipoActividad

object Notificaciones {

    const val CANAL_PEDIDOS = "pedidos"
    const val CANAL_SEGUIMIENTO = "seguimiento"
    const val CANAL_CONEXION = "conexion"
    const val CANAL_ALERTAS = "alertas"
    const val CANAL_PROMOCIONES = "promociones"
    const val CANAL_SEGURIDAD = "seguridad"

    // ids fijos; los avisos de un pedido usan el número del pedido
    const val ID_SERVICIO = 1
    const val ID_SINCRONIZACION = 2
    const val ID_STOCK = 3
    const val ID_PROMOCION = 4
    const val ID_CODIGO = 5
    const val ID_RECORDATORIO_BASE = 100_000

    fun crearCanales(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(
            listOf(
                canal(CANAL_PEDIDOS, "Estado de pedidos", NotificationManager.IMPORTANCE_DEFAULT, "En camino, por llegar y entregado"),
                canal(CANAL_SEGUIMIENTO, "Seguimiento activo", NotificationManager.IMPORTANCE_LOW, "Se muestra mientras hay repartidores en ruta"),
                canal(CANAL_CONEXION, "Sincronización", NotificationManager.IMPORTANCE_LOW, "Sincronización de pedidos por Wi-Fi"),
                canal(CANAL_ALERTAS, "Alertas del local", NotificationManager.IMPORTANCE_HIGH, "Stock bajo, pedidos demorados y entregas programadas"),
                canal(CANAL_PROMOCIONES, "Promociones", NotificationManager.IMPORTANCE_DEFAULT, "Ofertas vigentes de la pizzería"),
                canal(CANAL_SEGURIDAD, "Seguridad de la cuenta", NotificationManager.IMPORTANCE_HIGH, "Códigos para recuperar la contraseña")
            )
        )
    }

    private fun canal(id: String, nombre: String, importancia: Int, descripcion: String) =
        NotificationChannel(id, nombre, importancia).apply { description = descripcion }

    fun construir(
        context: Context,
        canal: String,
        titulo: String,
        texto: String,
        pedidoId: Int? = null,
        destino: PendingIntent? = null
    ): Notification =
        NotificationCompat.Builder(context, canal)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setColor(ContextCompat.getColor(context, R.color.azul_marino))
            .setOnlyAlertOnce(canal == CANAL_CONEXION)
            .setAutoCancel(true)
            .setContentIntent(destino ?: pedidoId?.let { abrirPedido(context, it) } ?: abrirApp(context))
            .build()

    fun puedeNotificar(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    // retorna false si el usuario no dio permiso; los avisos quedan en el historial
    fun mostrar(
        context: Context,
        id: Int,
        canal: String,
        titulo: String,
        texto: String,
        pedidoId: Int? = null,
        registrar: Boolean = true
    ): Boolean {
        if (registrar) {
            (context.applicationContext as? PizzeriaApplication)?.repositorio
                ?.registrarActividad(TipoActividad.NOTIFICACION, "$titulo. $texto", pedidoId)
        }
        if (!puedeNotificar(context)) return false
        NotificationManagerCompat.from(context).notify(id, construir(context, canal, titulo, texto, pedidoId))
        return true
    }

    // al tocar el aviso de un pedido se abre su detalle con un intent explícito
    private fun abrirPedido(context: Context, pedidoId: Int): PendingIntent =
        PendingIntent.getActivity(
            context,
            pedidoId,
            DetallePedidoActivity.crearIntent(context, pedidoId),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    private fun abrirApp(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, LoginActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
}
