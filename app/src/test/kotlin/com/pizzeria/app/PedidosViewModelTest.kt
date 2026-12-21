package com.pizzeria.app

import com.pizzeria.app.viewmodel.ActividadViewModel
import com.pizzeria.app.viewmodel.ConsultaViewModel
import com.pizzeria.app.viewmodel.MainViewModel
import com.pizzeria.app.viewmodel.PedidosViewModel
import com.pizzeria.app.viewmodel.RepartidoresViewModel
import com.pizzeria.data.logic.FiltroActividad
import com.pizzeria.data.logic.FiltroPedidos
import com.pizzeria.data.logic.OrdenPedidos
import com.pizzeria.data.model.Pedido.EstadoPedido
import com.pizzeria.data.model.Producto.Categoria
import com.pizzeria.data.model.TipoActividad
import com.pizzeria.data.model.TipoEntrega
import com.pizzeria.data.repository.AutenticacionRepositoryMemoria
import com.pizzeria.data.repository.DatosCliente
import com.pizzeria.data.repository.PizzeriaRepositoryMemoria
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

// Los ViewModels reflejan los cambios del repositorio compartido
class PedidosViewModelTest {

    @get:Rule
    val reglaMain = ReglaMainDispatcher()

    private val ahora = LocalDateTime.of(2026, 11, 10, 15, 0)
    private val repo = PizzeriaRepositoryMemoria(retardoMs = 0, reloj = { ahora })
    private val tareas = TareasFalsas()
    private val pedidos by lazy { PedidosViewModel(repo, tareas) { ahora } }

    @Test
    fun `el listado muestra primero el pedido mas reciente`() {
        assertEquals(listOf(1004, 1003, 1002, 1001), pedidos.pedidos.value.map { it.id })
        assertEquals("Diego Fuentes", pedidos.pedidos.value.first { it.id == 1002 }.cliente)
    }

    @Test
    fun `los filtros cambian el listado y el conteo por estado`() {
        assertEquals(2, pedidos.conteoPorEstado.value[EstadoPedido.LISTO])

        pedidos.cambiarFiltro(FiltroPedidos(estado = EstadoPedido.LISTO, orden = OrdenPedidos.ANTIGUOS))
        assertEquals(listOf(1001, 1004), pedidos.pedidos.value.map { it.id })

        pedidos.cambiarFiltro(FiltroPedidos(tipoEntrega = TipoEntrega.DOMICILIO))
        assertEquals(listOf(1002), pedidos.pedidos.value.map { it.id })

        pedidos.cambiarFiltro(FiltroPedidos(texto = "camila"))
        assertEquals(listOf(1004, 1001), pedidos.pedidos.value.map { it.id })
    }

    @Test
    fun `el detalle sigue al pedido seleccionado con su historial`() {
        pedidos.seleccionar(1002)
        assertEquals("Pedro Soto", pedidos.detalle.value?.repartidor)
        assertEquals(2, pedidos.historial.value.size)

        pedidos.avanzarEstado(1002)
        assertEquals(EstadoPedido.ENTREGADO, pedidos.detalle.value?.estado)
        assertFalse(pedidos.detalle.value!!.puedeCancelar)
        assertEquals(3, pedidos.historial.value.size)
    }

    @Test
    fun `cancelar actualiza el listado y el inventario`() {
        val masaAntes = repo.obtenerInventario().getValue("Masa")
        pedidos.cancelar(1003)

        assertEquals(EstadoPedido.CANCELADO, pedidos.pedidos.value.first { it.id == 1003 }.estado)
        assertEquals(masaAntes + 1, repo.obtenerInventario().getValue("Masa"))
        assertEquals("Pedido N°1003 cancelado.", pedidos.mensaje.value)
    }

    @Test
    fun `los cambios de estado avisan al cliente salvo la salida a reparto`() {
        pedidos.avanzarEstado(1001)
        pedidos.cancelar(1003)
        pedidos.avanzarEstado(1002)
        assertEquals(listOf(1001, 1003, 1002), tareas.avisos)

        pedidos.cancelar(1002)
        assertEquals(3, tareas.avisos.size)
    }

    @Test
    fun `un pedido en camino no se cancela`() {
        pedidos.cancelar(1002)
        assertEquals(EstadoPedido.EN_CAMINO, repo.buscarPedido(1002)?.estado)
        assertTrue(pedidos.mensaje.value!!.contains("no se puede cancelar"))
    }

    @Test
    fun `eliminar el pedido abierto avisa a la pantalla`() {
        pedidos.seleccionar(1003)
        pedidos.eliminar(1003)
        assertTrue(pedidos.pedidoEliminado)
        assertNull(pedidos.detalle.value)
        assertTrue(pedidos.pedidos.value.none { it.id == 1003 })
    }

    @Test
    fun `editar un pedido programa su recordatorio`() {
        pedidos.actualizar(1003, "Bien cocida", TipoEntrega.RETIRO, LocalTime.of(20, 0), "")
        assertEquals("Bien cocida", repo.buscarPedido(1003)?.notas)
        assertEquals(LocalDateTime.of(2026, 11, 10, 19, 50), tareas.recordatorios[1003])
    }

    @Test
    fun `las notas del historial se gestionan desde el detalle`() {
        pedidos.seleccionar(1001)
        pedidos.agregarNota(1001, "Cliente pidió servilletas")
        val nota = pedidos.historial.value.first { it.editable }
        assertEquals("Cliente pidió servilletas", nota.descripcion)

        pedidos.editarNota(nota.id, "Cliente pidió servilletas extra")
        assertTrue(pedidos.historial.value.first { it.editable }.editada)

        pedidos.eliminarNota(nota.id)
        assertTrue(pedidos.historial.value.none { it.editable })
    }

    @Test
    fun `despachar un pedido pendiente inicia el seguimiento`() = runTest {
        val diego = repo.obtenerClientes().first { it.nombre == "Diego Fuentes" }
        val agua = repo.obtenerMenu().first { it.nombre == "Agua mineral" }
        repeat(3) { repo.confirmarPedido(diego, listOf(agua), null) }
        assertEquals(EstadoPedido.EN_PREPARACION, repo.buscarPedido(1007)?.estado)

        pedidos.avanzarEstado(1002)
        pedidos.avanzarEstado(1007)

        assertEquals(EstadoPedido.EN_CAMINO, repo.buscarPedido(1007)?.estado)
        assertEquals(listOf(1007), tareas.seguidos)
        assertTrue(1007 !in tareas.avisos)
    }

    @Test
    fun `inicio, productos, repartidores y actividad se actualizan con el repositorio`() = runTest {
        val auth = AutenticacionRepositoryMemoria({ repo.obtenerClientes() }, retardoMs = 0)
        val inicio = MainViewModel(repo, auth)
        val consulta = ConsultaViewModel(repo)
        val repartidores = RepartidoresViewModel(repo)
        val actividad = ActividadViewModel(repo) { ahora }

        assertEquals(1002, repartidores.repartidores.value.first { it.nombre == "Pedro Soto" }.pedidoId)
        repo.registrarCliente(DatosCliente("Tomás Muñoz", "987654321", "tomas@correo.cl"))
        assertEquals(4, inicio.resumen.value.totalClientes)

        consulta.reabastecer("Piña")
        assertEquals(9, consulta.inventario.value.first { it.ingrediente == "Piña" }.cantidad)

        consulta.elegirCategoria(Categoria.BEBIDA)
        assertEquals(setOf(Categoria.BEBIDA), consulta.menu.value.keys)

        actividad.cambiarFiltro(FiltroActividad(tipos = setOf(TipoActividad.INVENTARIO)))
        assertEquals(1, actividad.actividades.value.size)
        assertTrue(actividad.exportar().contains("Piña: +5 unidades"))

        repo.actualizarProgreso(1002, 0.5f)
        assertEquals(0.5f, repartidores.repartidores.value.first { it.pedidoId == 1002 }.progreso)
        pedidos.avanzarEstado(1002)
        assertTrue(repartidores.repartidores.value.all { it.disponible })
    }
}
