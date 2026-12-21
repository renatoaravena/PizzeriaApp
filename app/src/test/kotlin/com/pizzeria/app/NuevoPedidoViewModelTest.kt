package com.pizzeria.app

import com.pizzeria.app.viewmodel.NuevoPedidoViewModel
import com.pizzeria.app.viewmodel.claveProducto
import com.pizzeria.data.model.Pedido.EstadoPedido
import com.pizzeria.data.model.Tamano
import com.pizzeria.data.model.TipoEntrega
import com.pizzeria.data.repository.PizzeriaRepositoryMemoria
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

// Integración ViewModel + repositorio real (sin Android)
class NuevoPedidoViewModelTest {

    @get:Rule
    val reglaMain = ReglaMainDispatcher()

    private val ahora = LocalDateTime.of(2026, 11, 10, 15, 0)
    private val repo = PizzeriaRepositoryMemoria(retardoMs = 0, reloj = { ahora })
    private val tareas = TareasFalsas()
    private val viewModel by lazy { NuevoPedidoViewModel(repo, tareas) { ahora } }

    private fun idDe(nombre: String) = repo.obtenerClientes().first { it.nombre == nombre }.id
    private val pepperoni = claveProducto("Pepperoni", Tamano.MEDIANA)

    @Test
    fun `el pedido no es valido sin cliente ni productos`() {
        val validacion = viewModel.validacion
        assertFalse(validacion.esValida)
        assertNull(validacion.totales)
    }

    @Test
    fun `elegir cliente sugiere su tipo de entrega`() {
        viewModel.elegirCliente(idDe("Diego Fuentes"))
        assertEquals(TipoEntrega.DOMICILIO, viewModel.validacion.tipoEntrega)
        viewModel.elegirCliente(idDe("Camila Rojas"))
        assertEquals(TipoEntrega.RETIRO, viewModel.validacion.tipoEntrega)
    }

    @Test
    fun `los totales y el stock se validan en tiempo real`() {
        viewModel.elegirCliente(idDe("Camila Rojas"))
        viewModel.cambiarCantidad(pepperoni, 4)
        viewModel.cambiarCantidad("Coca-Cola", 1)
        assertTrue(viewModel.validacion.esValida)
        assertNotNull(viewModel.validacion.totales)

        viewModel.cambiarCantidad(pepperoni, 5)
        val validacion = viewModel.validacion
        assertEquals(listOf("Pepperoni: faltan 2"), validacion.faltantes)
        assertFalse(validacion.esValida)
    }

    @Test
    fun `cada tamano lleva su cantidad y su precio`() {
        viewModel.elegirCliente(idDe("Camila Rojas"))
        viewModel.elegirTamano("Pepperoni", Tamano.FAMILIAR)
        assertEquals(Tamano.FAMILIAR, viewModel.formulario.tamanoDe("Pepperoni"))
        viewModel.cambiarCantidad(claveProducto("Pepperoni", Tamano.FAMILIAR), 1)
        viewModel.cambiarCantidad(claveProducto("Pepperoni", Tamano.PERSONAL), 2)

        assertEquals(listOf("1 x Pepperoni Familiar", "2 x Pepperoni Personal"), viewModel.validacion.resumen.sorted())
        assertEquals("\$25.620", viewModel.validacion.totales?.subtotal)
    }

    @Test
    fun `las notas largas y las entregas invalidas muestran error`() {
        viewModel.editarNotas("a".repeat(NuevoPedidoViewModel.MAX_NOTAS + 1))
        assertNotNull(viewModel.validacion.errorNotas)

        viewModel.elegirCliente(idDe("Camila Rojas"))
        viewModel.cambiarCantidad(pepperoni, 1)
        viewModel.elegirEntrega(TipoEntrega.DOMICILIO)
        assertNotNull(viewModel.validacion.errorEntrega)

        viewModel.elegirEntrega(TipoEntrega.RETIRO)
        viewModel.elegirHorario(LocalTime.of(15, 5))
        assertNotNull(viewModel.validacion.errorEntrega)
        assertFalse(viewModel.validacion.esValida)
    }

    @Test
    fun `la cantidad no baja de cero ni supera el maximo`() {
        viewModel.cambiarCantidad(pepperoni, -3)
        assertNull(viewModel.formulario.cantidades[pepperoni])
        viewModel.cambiarCantidad(pepperoni, 99)
        assertEquals(NuevoPedidoViewModel.MAX_UNIDADES, viewModel.formulario.cantidades[pepperoni])
    }

    @Test
    fun `pedido a domicilio se confirma y pasa al seguimiento`() {
        viewModel.elegirCliente(idDe("Diego Fuentes"))
        viewModel.cambiarCantidad(claveProducto("Vegetariana", Tamano.MEDIANA), 1)
        viewModel.confirmarPedido()

        assertEquals(1005, viewModel.pedidoConfirmado)
        assertEquals(listOf(1005), tareas.seguidos)
        assertTrue(tareas.avisos.isEmpty())
        assertEquals(EstadoPedido.EN_CAMINO, repo.buscarPedido(1005)?.estado)
        assertEquals(0, viewModel.validacion.cantidadProductos)
    }

    @Test
    fun `pedido programado agenda el recordatorio y no sale a reparto`() {
        viewModel.elegirCliente(idDe("Diego Fuentes"))
        viewModel.cambiarCantidad(claveProducto("Vegetariana", Tamano.MEDIANA), 1)
        viewModel.elegirHorario(LocalTime.of(20, 0))
        viewModel.editarIndicaciones("Casa azul")
        viewModel.confirmarPedido()

        assertEquals(EstadoPedido.EN_PREPARACION, repo.buscarPedido(1005)?.estado)
        assertEquals(listOf(1005), tareas.avisos)
        assertEquals(LocalDateTime.of(2026, 11, 10, 19, 50), tareas.recordatorios[1005])
        assertTrue(tareas.seguidos.isEmpty())
    }

    @Test
    fun `pedido con retiro en local no usa el seguimiento`() {
        viewModel.elegirCliente(idDe("Camila Rojas"))
        viewModel.cambiarCantidad(claveProducto("Hawaiana", Tamano.MEDIANA), 1)
        viewModel.confirmarPedido()

        assertEquals(EstadoPedido.LISTO, repo.buscarPedido(1005)?.estado)
        assertTrue(tareas.seguidos.isEmpty())
        assertEquals(listOf(1005), tareas.avisos)
        assertNull(tareas.recordatorios[1005])
    }

    @Test
    fun `alerta cuando un pedido deja ingredientes bajo el minimo`() {
        viewModel.elegirCliente(idDe("Camila Rojas"))
        viewModel.cambiarCantidad(pepperoni, 3)
        viewModel.confirmarPedido()

        assertEquals(1, tareas.alertasStock.size)
        assertTrue(tareas.alertasStock.first().any { it.startsWith("Pepperoni") })
    }
}
