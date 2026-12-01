package com.pizzeria.data

import com.pizzeria.data.model.Pedido.EstadoPedido
import com.pizzeria.data.repository.PizzeriaRepository
import com.pizzeria.utils.Resultado
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PizzeriaRepositoryTest {

    private lateinit var repo: PizzeriaRepository

    @Before
    fun cargar() = runTest {
        repo = PizzeriaRepository(retardoMs = 0)
        repo.cargarMenuEInventario()
        repo.cargarClientesYRepartidores()
        repo.cargarPedidos()
    }

    private fun producto(nombre: String) = repo.obtenerMenu().first { it.nombre == nombre }
    private fun cliente(nombre: String) = repo.obtenerClientes().first { it.nombre == nombre }

    @Test
    fun `la carga inicial deja el resumen de la semana 5`() = runTest {
        val resumen = repo.generarResumen()
        assertEquals(3, resumen.totalClientes)
        assertEquals(4, resumen.totalPedidos)
        assertEquals("Valentina Soto", resumen.ultimoCliente)
        assertEquals(7, repo.obtenerMenu().size)
    }

    @Test
    fun `cargar dos veces no duplica datos`() = runTest {
        repo.cargarMenuEInventario()
        repo.cargarClientesYRepartidores()
        repo.cargarPedidos()
        assertEquals(3, repo.obtenerClientes().size)
        assertEquals(4, repo.obtenerPedidos().size)
    }

    @Test
    fun `registrar cliente nuevo actualiza el ultimo cliente`() = runTest {
        val resultado = repo.registrarCliente("Tomás Muñoz", "987654321", "tomas@correo.cl", "")
        assertTrue(resultado is Resultado.Exito && resultado.valor.esNuevo)
        val cliente = (resultado as Resultado.Exito).valor.cliente
        assertEquals("+56 9 8765 4321", cliente.telefono)
        assertTrue(cliente.esRetiroEnLocal)
        assertEquals("Tomás Muñoz", repo.resumenActual().ultimoCliente)
    }

    @Test
    fun `registrar cliente repetido no lo duplica`() = runTest {
        val resultado = repo.registrarCliente("CAMILA ROJAS", "911112222", "camila.rojas@correo.cl", "")
        assertFalse((resultado as Resultado.Exito).valor.esNuevo)
        assertEquals(3, repo.obtenerClientes().size)
    }

    @Test
    fun `registrar cliente con datos invalidos retorna error`() = runTest {
        val resultado = repo.registrarCliente("J4", "123", "malcorreo", "")
        assertTrue(resultado is Resultado.Error)
    }

    @Test
    fun `confirmar pedido descuenta inventario y asigna estado`() = runTest {
        val resultado = repo.confirmarPedido(cliente("Valentina Soto"), listOf(producto("Pepperoni"), producto("Pepperoni")), " ")
        val confirmado = (resultado as Resultado.Exito).valor
        assertEquals(1005, confirmado.pedido.id)
        assertEquals(EstadoPedido.LISTO, confirmado.pedido.estado)   // retiro en local
        assertEquals(null, confirmado.pedido.notas)
        assertEquals(4, repo.obtenerInventario()["Pepperoni"])
        assertEquals(5, repo.obtenerPedidos().size)
    }

    @Test
    fun `pedido a domicilio usa al repartidor mas cercano y luego se entrega`() = runTest {
        val resultado = repo.confirmarPedido(cliente("Diego Fuentes"), listOf(producto("Vegetariana")), "Timbre malo")
        val pedido = (resultado as Resultado.Exito).valor.pedido
        assertEquals(EstadoPedido.EN_CAMINO, pedido.estado)
        assertEquals("María González", pedido.repartidor?.nombre)

        repo.avanzarEstado(pedido.id)
        assertEquals(EstadoPedido.ENTREGADO, pedido.estado)
        assertTrue(pedido.repartidor!!.disponible)
    }

    @Test
    fun `pedido sin stock suficiente es rechazado sin tocar el inventario`() = runTest {
        val inventarioAntes = repo.obtenerInventario()
        val resultado = repo.confirmarPedido(cliente("Camila Rojas"), List(5) { producto("Hawaiana") }, null)
        assertTrue(resultado is Resultado.Error)
        assertEquals(inventarioAntes, repo.obtenerInventario())
        assertEquals(4, repo.obtenerPedidos().size)
    }

    @Test
    fun `reabastecer suma unidades`() = runTest {
        val resultado = repo.reabastecerIngrediente("Piña", 5)
        assertEquals(Resultado.Exito(9), resultado)
    }
}
