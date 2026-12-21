package com.pizzeria.app

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.net.ConnectivityManager
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.pizzeria.app.activity.MainActivity
import com.pizzeria.app.receiver.ConectividadReceiver
import com.pizzeria.app.service.SeguimientoPedidoService
import com.pizzeria.app.util.Notificaciones
import com.pizzeria.app.worker.RecordatorioWorker
import com.pizzeria.app.worker.SeguimientoWorker
import com.pizzeria.app.worker.SincronizacionWorker
import com.pizzeria.data.model.Pedido.EstadoPedido
import com.pizzeria.data.model.TipoActividad
import com.pizzeria.utils.Resultado
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// Service, Workers y Broadcast Receiver conectados con el repositorio y las notificaciones
@RunWith(AndroidJUnit4::class)
class ComponentesSegundoPlanoTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val app = context.applicationContext as PizzeriaApplication
    private val repo = app.repositorio
    private val notificaciones = context.getSystemService(NotificationManager::class.java)

    @Before
    fun preparar() {
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        Sesiones.personal()
    }

    private fun notificacionActiva(id: Int) = notificaciones.activeNotifications.any { it.id == id }

    @Test
    fun elServiceEntregaElPedidoYNotifica() = runBlocking {
        // deja a todos los repartidores libres para que el pedido salga a reparto
        repo.obtenerPedidos().filter { it.estado == EstadoPedido.EN_CAMINO }.forEach { repo.avanzarEstado(it.id) }
        val diego = repo.obtenerClientes().first { it.nombre == "Diego Fuentes" }
        val agua = repo.obtenerMenu().first { it.nombre == "Agua mineral" }
        val pedido = (repo.confirmarPedido(diego, listOf(agua), null) as Resultado.Exito).valor.pedido
        assertEquals(EstadoPedido.EN_CAMINO, pedido.estado)

        ActivityScenario.launch(MainActivity::class.java).use {
            app.tareas.seguirEntrega(pedido.id)

            var progresoVisto = 0f
            val limite = System.currentTimeMillis() + SeguimientoPedidoService.TIEMPO_ENTREGA_MS + 10_000
            while (pedido.estado != EstadoPedido.ENTREGADO && System.currentTimeMillis() < limite) {
                progresoVisto = maxOf(progresoVisto, pedido.progresoEntrega)
                Thread.sleep(500)
            }
            assertEquals(EstadoPedido.ENTREGADO, pedido.estado)
            assertTrue(progresoVisto > 0.5f)
            assertTrue(pedido.repartidor!!.disponible)

            Thread.sleep(500)
            assertTrue(notificacionActiva(pedido.id))
            assertTrue(repo.actividadesDePedido(pedido.id).any { it.tipo == TipoActividad.NOTIFICACION })
        }
    }

    @Test
    fun losCambiosDeEstadoNotificanAlCliente() = runBlocking {
        val listo = repo.obtenerPedidos().first { it.estado == EstadoPedido.LISTO }
        notificaciones.cancel(listo.id)
        app.tareas.avisarEstado(listo.id)
        Thread.sleep(300)
        val aviso = notificaciones.activeNotifications.first { it.id == listo.id }
        assertEquals("Pedido N°${listo.id} listo para retirar", aviso.notification.extras.getString("android.title"))

        repo.avanzarEstado(listo.id)
        app.tareas.avisarEstado(listo.id)
        Thread.sleep(300)
        val entregado = notificaciones.activeNotifications.first { it.id == listo.id }
        assertEquals("Pedido N°${listo.id} entregado", entregado.notification.extras.getString("android.title"))
    }

    @Test
    fun elWorkerDeSincronizacionFuncionaSinLaApp() = runBlocking {
        val worker = TestListenableWorkerBuilder<SincronizacionWorker>(app).build()
        assertEquals(ListenableWorker.Result.success(), worker.doWork())
        assertNotNull(repo.resumenActual().ultimaSincronizacion)
        assertEquals(TipoActividad.SINCRONIZACION, repo.obtenerActividades().last().tipo)
    }

    @Test
    fun elRecordatorioAvisaSoloSiLaCondicionSigueVigente() = runBlocking {
        val pendiente = repo.obtenerPedidos().first { it.estado == EstadoPedido.EN_PREPARACION && it.entrega.horario == null }
        val idAviso = Notificaciones.ID_RECORDATORIO_BASE + pendiente.id
        notificaciones.cancel(idAviso)

        val demorado = TestListenableWorkerBuilder<RecordatorioWorker>(app)
            .setInputData(RecordatorioWorker.datos(pendiente.id, RecordatorioWorker.Tipo.DEMORADO))
            .build()
        assertEquals(ListenableWorker.Result.success(), demorado.doWork())
        Thread.sleep(300)
        assertTrue(notificacionActiva(idAviso))

        notificaciones.cancel(idAviso)
        val sinHorario = TestListenableWorkerBuilder<RecordatorioWorker>(app)
            .setInputData(RecordatorioWorker.datos(pendiente.id, RecordatorioWorker.Tipo.PROGRAMADO))
            .build()
        sinHorario.doWork()
        Thread.sleep(300)
        assertFalse(notificacionActiva(idAviso))
    }

    @Test
    fun losWorkersRechazanDatosInvalidos() = runBlocking {
        val sinDatos = TestListenableWorkerBuilder<SeguimientoWorker>(app).build()
        assertEquals(ListenableWorker.Result.failure(), sinDatos.doWork())

        val entregado = repo.obtenerPedidos().firstOrNull { !it.estaActivo }?.id ?: 1001
        val yaEntregado = TestListenableWorkerBuilder<SeguimientoWorker>(app)
            .setInputData(SeguimientoWorker.datos(entregado))
            .build()
        assertEquals(ListenableWorker.Result.success(), yaEntregado.doWork())

        val sinTipo = TestListenableWorkerBuilder<RecordatorioWorker>(app).build()
        assertEquals(ListenableWorker.Result.failure(), sinTipo.doWork())
    }

    @Suppress("DEPRECATION")
    @Test
    fun elReceiverSincronizaAlConectarseAWifi() {
        assumeTrue("El emulador debe tener Wi-Fi activo", ConectividadReceiver.hayWifi(context))
        ConectividadReceiver.conectadoAWifi = false

        ConectividadReceiver().onReceive(context, Intent(ConnectivityManager.CONNECTIVITY_ACTION))

        assertNotNull(repo.resumenActual().ultimaSincronizacion)
        assertTrue(ConectividadReceiver.conectadoAWifi)
    }

    @Suppress("DEPRECATION")
    @Test
    fun elReceiverIgnoraEventosRepetidos() {
        assumeTrue(ConectividadReceiver.hayWifi(context))
        ConectividadReceiver.conectadoAWifi = true
        val versionAntes = repo.version.value

        ConectividadReceiver().onReceive(context, Intent(ConnectivityManager.CONNECTIVITY_ACTION))

        assertEquals(versionAntes, repo.version.value)
    }
}
