package com.pizzeria.app.provider

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import com.pizzeria.app.PizzeriaApplication
import com.pizzeria.data.model.Pedido

// Comparte los pedidos con otras apps (solo lectura). Rutas:
// content://com.pizzeria.app.pedidos/pedidos     -> todos
// content://com.pizzeria.app.pedidos/pedidos/1005 -> uno
class PedidosProvider : ContentProvider() {

    private val uriMatcher = UriMatcher(UriMatcher.NO_MATCH).apply {
        addURI(PedidosContrato.AUTORIDAD, "pedidos", LISTA)
        addURI(PedidosContrato.AUTORIDAD, "pedidos/#", PEDIDO)
    }

    private val repo
        get() = (context?.applicationContext as? PizzeriaApplication)?.repositorio
            ?: throw IllegalStateException("La aplicación aún no está disponible")

    override fun onCreate(): Boolean = true

    // selection y sortOrder no se usan: se entregan todos los pedidos ordenados por id
    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val pedidos = when (uriMatcher.match(uri)) {
            LISTA -> repo.obtenerPedidos()
            PEDIDO -> listOfNotNull(repo.buscarPedido(ContentUris.parseId(uri).toInt()))
            else -> throw IllegalArgumentException("URI no soportada: $uri")
        }
        val columnas = projection ?: PedidosContrato.COLUMNAS
        val cursor = MatrixCursor(columnas)
        pedidos.forEach { pedido ->
            val fila = fila(pedido)
            cursor.addRow(columnas.map { fila[it] })
        }
        context?.let { cursor.setNotificationUri(it.contentResolver, PedidosContrato.CONTENT_URI) }
        return cursor
    }

    private fun fila(pedido: Pedido): Map<String, Any?> = mapOf(
        PedidosContrato.ID to pedido.id,
        PedidosContrato.CLIENTE to pedido.cliente.nombre,
        PedidosContrato.TELEFONO to pedido.cliente.telefono,
        PedidosContrato.DIRECCION to pedido.cliente.direccion,
        PedidosContrato.ESTADO to pedido.estado.descripcion,
        PedidosContrato.TOTAL to pedido.calcularTotal().total,
        PedidosContrato.FECHA to pedido.fecha.toString(),
        PedidosContrato.REPARTIDOR to pedido.repartidor?.nombre,
        PedidosContrato.ENTREGA to pedido.entrega.descripcion
    )

    override fun getType(uri: Uri): String = when (uriMatcher.match(uri)) {
        LISTA -> PedidosContrato.TIPO_LISTA
        PEDIDO -> PedidosContrato.TIPO_PEDIDO
        else -> throw IllegalArgumentException("URI no soportada: $uri")
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri =
        throw UnsupportedOperationException("Los pedidos se registran desde la app")

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("Los pedidos se actualizan desde la app")

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("Los pedidos se cancelan desde la app")

    private companion object {
        const val LISTA = 1
        const val PEDIDO = 2
    }
}
