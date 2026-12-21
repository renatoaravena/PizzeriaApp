package com.pizzeria.app

import android.content.ContentUris
import android.content.ContentValues
import android.content.pm.PermissionInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.pizzeria.app.provider.PedidosContrato
import com.pizzeria.app.provider.exportarPedidos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PedidosProviderTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val resolver = context.contentResolver
    private val repo = (context.applicationContext as PizzeriaApplication).repositorio

    @Test
    fun consultaTodosLosPedidos() {
        resolver.query(PedidosContrato.CONTENT_URI, null, null, null, null)!!.use { cursor ->
            assertEquals(repo.obtenerPedidos().size, cursor.count)
            assertEquals(PedidosContrato.COLUMNAS.toList(), cursor.columnNames.toList())
            cursor.moveToFirst()
            assertEquals(1001, cursor.getInt(cursor.getColumnIndexOrThrow(PedidosContrato.ID)))
            assertEquals("Camila Rojas", cursor.getString(cursor.getColumnIndexOrThrow(PedidosContrato.CLIENTE)))
        }
    }

    @Test
    fun consultaUnPedidoConProyeccion() {
        val uri = ContentUris.withAppendedId(PedidosContrato.CONTENT_URI, 1002)
        val columnas = arrayOf(PedidosContrato.CLIENTE, PedidosContrato.ESTADO)
        resolver.query(uri, columnas, null, null, null)!!.use { cursor ->
            assertEquals(1, cursor.count)
            assertEquals(2, cursor.columnCount)
            cursor.moveToFirst()
            assertEquals("Diego Fuentes", cursor.getString(0))
            assertEquals(repo.buscarPedido(1002)!!.estado.descripcion, cursor.getString(1))
        }
    }

    @Test
    fun entregaLosTiposMime() {
        assertEquals(PedidosContrato.TIPO_LISTA, resolver.getType(PedidosContrato.CONTENT_URI))
        assertEquals(PedidosContrato.TIPO_PEDIDO, resolver.getType(ContentUris.withAppendedId(PedidosContrato.CONTENT_URI, 1)))
    }

    @Test(expected = UnsupportedOperationException::class)
    fun esDeSoloLectura() {
        resolver.insert(PedidosContrato.CONTENT_URI, ContentValues())
    }

    @Test
    fun estaProtegidoConPermisoDeFirma() {
        val permiso = context.packageManager.getPermissionInfo(PedidosContrato.PERMISO, 0)
        assertEquals(PermissionInfo.PROTECTION_SIGNATURE, permiso.protection)

        val proveedor = context.packageManager.resolveContentProvider(PedidosContrato.AUTORIDAD, 0)!!
        assertEquals(PedidosContrato.PERMISO, proveedor.readPermission)
        assertTrue(proveedor.exported)
    }

    @Test
    fun incluyeLaPreferenciaDeEntrega() {
        val uri = ContentUris.withAppendedId(PedidosContrato.CONTENT_URI, 1002)
        resolver.query(uri, arrayOf(PedidosContrato.ENTREGA), null, null, null)!!.use { cursor ->
            cursor.moveToFirst()
            assertTrue(cursor.getString(0).startsWith("Despacho a domicilio"))
        }
    }

    @Test
    fun exportaUnaLineaPorPedido() {
        val csv = resolver.exportarPedidos().lines()
        assertEquals(repo.obtenerPedidos().size + 1, csv.size)
        assertTrue(csv[1].startsWith("1001;Camila Rojas"))
    }
}
