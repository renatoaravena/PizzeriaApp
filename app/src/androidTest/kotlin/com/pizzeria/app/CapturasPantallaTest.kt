package com.pizzeria.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.pizzeria.app.activity.ActividadActivity
import com.pizzeria.app.activity.ClientesActivity
import com.pizzeria.app.activity.DetallePedidoActivity
import com.pizzeria.app.activity.LoginActivity
import com.pizzeria.app.activity.MainActivity
import com.pizzeria.app.activity.NuevoPedidoActivity
import com.pizzeria.app.activity.PedidosActivity
import com.pizzeria.app.activity.PortalClienteActivity
import com.pizzeria.app.activity.ProductosActivity
import com.pizzeria.app.activity.RepartidoresActivity
import androidx.work.testing.TestListenableWorkerBuilder
import com.pizzeria.app.worker.RecordatorioWorker
import com.pizzeria.data.model.Pedido.EstadoPedido
import com.pizzeria.utils.Resultado
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

// Recorre todas las pantallas con datos reales y guarda una captura de cada una según el tamaño del dispositivo
@RunWith(AndroidJUnit4::class)
class CapturasPantallaTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val carpeta = File(context.getExternalFilesDir(null), "capturas").apply { mkdirs() }

    private val prefijo: String
        get() {
            val configuracion = context.resources.configuration
            return when {
                configuracion.smallestScreenWidthDp >= 600 -> "tablet"
                configuracion.orientation == Configuration.ORIENTATION_LANDSCAPE -> "telefono_horizontal"
                else -> "telefono_vertical"
            }
        }

    @Before
    fun preparar() {
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun capturar(nombre: String) {
        compose.waitForIdle()
        Thread.sleep(900)
        val imagen = instrumentation.uiAutomation.takeScreenshot() ?: return
        File(carpeta, "${prefijo}_$nombre.png").outputStream().use { imagen.compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertTrue(File(carpeta, "${prefijo}_$nombre.png").length() > 0)
    }

    private fun <A : Activity> pantalla(nombre: String, clase: Class<A>, antes: () -> Unit = {}) {
        ActivityScenario.launch(clase).use {
            antes()
            capturar(nombre)
        }
    }

    private val app get() = context.applicationContext as PizzeriaApplication

    @Test
    fun capturarTodasLasPantallas() {
        Sesiones.cerrar()
        pantalla("01_ingreso", LoginActivity::class.java)
        pantalla("02_recuperacion", LoginActivity::class.java) {
            compose.onNodeWithText("¿Olvidaste tu contraseña?").performClick()
        }

        Sesiones.personal()
        pantalla("03_inicio", MainActivity::class.java)
        pantalla("04_pedidos", PedidosActivity::class.java)
        pantalla("05_nuevo_pedido", NuevoPedidoActivity::class.java) {
            compose.onNodeWithText("Cliente").performClick()
            compose.onNodeWithText("Diego Fuentes").performClick()
            compose.onAllNodesWithText("+")[0].performScrollTo().performClick()
        }
        ActivityScenario.launch<DetallePedidoActivity>(DetallePedidoActivity.crearIntent(context, 1002)).use {
            capturar("06_detalle_pedido")
        }
        pantalla("07_clientes", ClientesActivity::class.java)
        pantalla("08_productos", ProductosActivity::class.java)
        pantalla("09_repartidores", RepartidoresActivity::class.java)
        pantalla("10_actividad", ActividadActivity::class.java)

        Sesiones.cerrar()
        Sesiones.cliente()
        ActivityScenario.launch<PortalClienteActivity>(
            Intent(context, PortalClienteActivity::class.java)
        ).use { capturar("11_portal_cliente") }
        Sesiones.cerrar()
    }

    // las alertas automáticas reales, vistas en el panel de notificaciones
    @Test
    fun capturarNotificaciones() = runBlocking {
        assumeTrue(prefijo == "telefono_vertical")
        Sesiones.personal()
        val repo = app.repositorio
        repo.obtenerPedidos().filter { it.estado == EstadoPedido.EN_CAMINO }.forEach { repo.avanzarEstado(it.id) }
        val diego = repo.obtenerClientes().first { it.nombre == "Diego Fuentes" }
        val pizza = repo.obtenerMenu().first { it.nombre == "Pepperoni" }
        val pedido = (repo.confirmarPedido(diego, List(3) { pizza }, null) as Resultado.Exito).valor.pedido

        ActivityScenario.launch(MainActivity::class.java).use {
            app.tareas.seguirEntrega(pedido.id)
            app.tareas.alertarStockBajo(listOf("Pepperoni (2)"))
            app.tareas.anunciarPromocion("Camila")
            TestListenableWorkerBuilder<RecordatorioWorker>(app)
                .setInputData(RecordatorioWorker.datos(1003, RecordatorioWorker.Tipo.DEMORADO))
                .build()
                .doWork()
            Thread.sleep(1_500)
            instrumentation.uiAutomation.executeShellCommand("cmd statusbar expand-notifications").close()
            Thread.sleep(1_500)
            capturar("12_notificaciones")
            instrumentation.uiAutomation.executeShellCommand("cmd statusbar collapse").close()
        }
        Sesiones.cerrar()
    }
}
