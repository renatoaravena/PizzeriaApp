package com.pizzeria.app.provider

import android.content.ContentResolver
import com.pizzeria.utils.formatearPesos

// Lee los pedidos a través del Content Provider (igual que lo haría otra app) y arma un CSV
fun ContentResolver.exportarPedidos(): String {
    val lineas = mutableListOf("id;cliente;telefono;direccion;estado;total;fecha;repartidor;entrega")
    query(PedidosContrato.CONTENT_URI, PedidosContrato.COLUMNAS, null, null, null)?.use { cursor ->
        while (cursor.moveToNext()) {
            val columna = { nombre: String -> cursor.getColumnIndexOrThrow(nombre) }
            lineas += listOf(
                cursor.getInt(columna(PedidosContrato.ID)).toString(),
                cursor.getString(columna(PedidosContrato.CLIENTE)),
                cursor.getString(columna(PedidosContrato.TELEFONO)),
                cursor.getString(columna(PedidosContrato.DIRECCION)),
                cursor.getString(columna(PedidosContrato.ESTADO)),
                formatearPesos(cursor.getDouble(columna(PedidosContrato.TOTAL))),
                cursor.getString(columna(PedidosContrato.FECHA)),
                cursor.getString(columna(PedidosContrato.REPARTIDOR)) ?: "-",
                cursor.getString(columna(PedidosContrato.ENTREGA))
            ).joinToString(";")
        }
    }
    return lineas.joinToString("\n")
}
