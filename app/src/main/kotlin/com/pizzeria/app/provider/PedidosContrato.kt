package com.pizzeria.app.provider

import android.net.Uri
import android.provider.BaseColumns
import androidx.core.net.toUri

// Lo que necesita saber otra app para leer los pedidos
object PedidosContrato {
    const val AUTORIDAD = "com.pizzeria.app.pedidos"
    val CONTENT_URI: Uri = "content://$AUTORIDAD/pedidos".toUri()

    // permiso de firma: solo apps firmadas por el mismo desarrollador pueden leer
    const val PERMISO = "com.pizzeria.app.permission.ACCESO_PEDIDOS"

    const val ID = BaseColumns._ID
    const val CLIENTE = "cliente"
    const val TELEFONO = "telefono"
    const val DIRECCION = "direccion"
    const val ESTADO = "estado"
    const val TOTAL = "total"
    const val FECHA = "fecha"
    const val REPARTIDOR = "repartidor"
    const val ENTREGA = "entrega"

    val COLUMNAS = arrayOf(ID, CLIENTE, TELEFONO, DIRECCION, ESTADO, TOTAL, FECHA, REPARTIDOR, ENTREGA)

    const val TIPO_LISTA = "vnd.android.cursor.dir/vnd.com.pizzeria.pedido"
    const val TIPO_PEDIDO = "vnd.android.cursor.item/vnd.com.pizzeria.pedido"
}
