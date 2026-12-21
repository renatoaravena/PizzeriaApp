package com.pizzeria.app

import android.Manifest
import android.app.NotificationManager
import android.content.ContentUris
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.pizzeria.app.activity.NuevoPedidoActivity
import com.pizzeria.app.provider.PedidosContrato
import com.pizzeria.data.model.Pedido.EstadoPedido
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Recorrido completo: formulario -> repositorio -> Service y notificación -> Content Provider
@RunWith(AndroidJUnit4::class)
class IntegracionTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val repo = (context.applicationContext as PizzeriaApplication).repositorio

    @Before
    fun preparar() = runBlocking {
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        Sesiones.personal()
        repo.obtenerPedidos().filter { it.estado == EstadoPedido.EN_CAMINO }.forEach { repo.avanzarEstado(it.id) }
        repo.reabastecerIngrediente("Agua mineral", 5)
        Unit
    }

    @Test
    fun unPedidoConfirmadoEnPantallaLlegaAlServiceYAlContentProvider() {
        val ultimoId = repo.obtenerPedidos().maxOf { it.id }

        ActivityScenario.launch(NuevoPedidoActivity::class.java).use {
            compose.onNodeWithText("Cliente").performClick()
            compose.onNodeWithText("Diego Fuentes").performClick()
            compose.onAllNodesWithText("+")[4].performScrollTo().performClick()
            compose.onNodeWithText("Confirmar pedido").performScrollTo().performClick()

            compose.waitUntil(5_000) { repo.obtenerPedidos().any { it.id > ultimoId } }
            val pedido = repo.obtenerPedidos().first { it.id > ultimoId }
            assertEquals(EstadoPedido.EN_CAMINO, pedido.estado)

            compose.waitUntil(5_000) {
                compose.onAllNodesWithText("Pedido N°${pedido.id}").fetchSemanticsNodes().isNotEmpty()
            }

            val notificaciones = context.getSystemService(NotificationManager::class.java)
            compose.waitUntil(5_000) { notificaciones.activeNotifications.any { it.id == pedido.id } }

            val uri = ContentUris.withAppendedId(PedidosContrato.CONTENT_URI, pedido.id.toLong())
            context.contentResolver.query(uri, arrayOf(PedidosContrato.CLIENTE, PedidosContrato.ESTADO), null, null, null)!!.use {
                assertTrue(it.moveToFirst())
                assertEquals("Diego Fuentes", it.getString(0))
                assertEquals("En camino", it.getString(1))
            }
        }
    }
}
