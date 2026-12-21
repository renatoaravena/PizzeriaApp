package com.pizzeria.data

import com.pizzeria.data.model.Pedido.EstadoPedido
import com.pizzeria.data.model.Pizza
import com.pizzeria.data.model.PreferenciaEntrega
import com.pizzeria.data.model.Tamano
import com.pizzeria.data.model.TipoActividad
import com.pizzeria.data.model.TipoEntrega
import com.pizzeria.data.repository.DatosCliente
import com.pizzeria.data.repository.PizzeriaRepositoryMemoria
import com.pizzeria.utils.Resultado
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

class PizzeriaRepositoryTest {

    private val ahora = LocalDateTime.of(2026, 11, 10, 15, 0)
    private val repo = PizzeriaRepositoryMemoria(retardoMs = 0, reloj = { ahora })

    private fun producto(nombre: String) = repo.obtenerMenu().first { it.nombre == nombre }
    private fun cliente(nombre: String) = repo.obtenerClientes().first { it.nombre == nombre }
    private fun <T> Resultado<T>.valor() = (this as Resultado.Exito).valor
    private fun ultimaActividad() = repo.obtenerActividades().last()

    @Test
    fun `los datos iniciales quedan cargados al crear el repositorio`() {
        val resumen = repo.resumenActual()
        assertEquals(3, resumen.totalClientes)
        assertEquals(4, resumen.totalPedidos)
        assertEquals("Valentina Soto", resumen.ultimoCliente)
        assertEquals(7, repo.obtenerMenu().size)
        assertTrue(repo.obtenerActividades().isNotEmpty())
    }

    @Test
    fun `registrar cliente nuevo actualiza el ultimo cliente y el historial`() = runTest {
        val resultado = repo.registrarCliente(DatosCliente("Tomás Muñoz", "987654321", "tomas@correo.cl", "", "Sin aceitunas"))
        assertTrue(resultado.valor().esNuevo)
        val cliente = resultado.valor().cliente
        assertEquals("+56 9 8765 4321", cliente.telefono)
        assertEquals("Sin aceitunas", cliente.preferencias)
        assertTrue(cliente.esRetiroEnLocal)
        assertEquals("Tomás Muñoz", repo.resumenActual().ultimoCliente)
        assertEquals(TipoActividad.CLIENTE, ultimaActividad().tipo)
    }

    @Test
    fun `registrar cliente repetido no lo duplica`() = runTest {
        val resultado = repo.registrarCliente(DatosCliente("CAMILA ROJAS", "911112222", "camila.rojas@correo.cl"))
        assertFalse(resultado.valor().esNuevo)
        assertEquals(3, repo.obtenerClientes().size)
    }

    @Test
    fun `registrar cliente con correo ajeno o datos invalidos retorna error`() = runTest {
        assertTrue(repo.registrarCliente(DatosCliente("Otro Nombre", "911112222", "camila.rojas@correo.cl")) is Resultado.Error)
        assertTrue(repo.registrarCliente(DatosCliente("J4", "123", "malcorreo")) is Resultado.Error)
        assertTrue(repo.registrarCliente(DatosCliente("Ana Díaz", "911112222", "ana@correo.cl", preferencias = "x".repeat(121))) is Resultado.Error)
    }

    @Test
    fun `actualizar cliente cambia sus datos`() = runTest {
        val camila = cliente("Camila Rojas")
        val resultado = repo.actualizarCliente(camila.id, DatosCliente("Camila Rojas", "955556666", "camila.rojas@correo.cl", "Av. Matta 50", "Masa delgada"))
        assertTrue(resultado is Resultado.Exito)
        assertEquals("+56 9 5555 6666", camila.telefono)
        assertEquals("Av. Matta 50", camila.direccion)
        assertFalse(camila.esRetiroEnLocal)
        assertEquals(TipoActividad.CLIENTE, ultimaActividad().tipo)
    }

    @Test
    fun `actualizar cliente con el correo de otro es rechazado`() = runTest {
        val camila = cliente("Camila Rojas")
        val resultado = repo.actualizarCliente(camila.id, DatosCliente("Camila Rojas", "912345678", "diego.fuentes@correo.cl"))
        assertTrue(resultado is Resultado.Error)
        assertEquals("camila.rojas@correo.cl", camila.correo)
    }

    @Test
    fun `no se elimina un cliente con pedidos activos`() = runTest {
        val resultado = repo.eliminarCliente(cliente("Valentina Soto").id)
        assertTrue(resultado is Resultado.Error)
        assertEquals(3, repo.obtenerClientes().size)
    }

    @Test
    fun `eliminar cliente sin pedidos activos`() = runTest {
        val nuevo = repo.registrarCliente(DatosCliente("Tomás Muñoz", "987654321", "tomas@correo.cl")).valor().cliente
        assertTrue(repo.eliminarCliente(nuevo.id) is Resultado.Exito)
        assertNull(repo.buscarCliente(nuevo.id))
    }

    @Test
    fun `confirmar pedido descuenta inventario y asigna estado`() = runTest {
        val resultado = repo.confirmarPedido(cliente("Valentina Soto"), listOf(producto("Pepperoni"), producto("Pepperoni")), " ")
        val confirmado = resultado.valor()
        assertEquals(1005, confirmado.pedido.id)
        assertEquals(EstadoPedido.LISTO, confirmado.pedido.estado)
        assertNull(confirmado.pedido.notas)
        assertEquals(4, repo.obtenerInventario()["Pepperoni"])
        assertEquals(5, repo.obtenerPedidos().size)
        assertTrue(repo.actividadesDePedido(1005).any { it.tipo == TipoActividad.PEDIDO_CREADO })
    }

    @Test
    fun `pizza familiar cobra el precio de su tamano`() = runTest {
        val familiar = (producto("Pepperoni") as Pizza).conTamano(Tamano.FAMILIAR)
        val pedido = repo.confirmarPedido(cliente("Valentina Soto"), listOf(familiar), null).valor().pedido
        assertEquals(12140.0, pedido.calcularTotal().subtotal, 0.0)
        assertEquals("Pepperoni Familiar", pedido.productos.first().nombreCompleto)
    }

    @Test
    fun `pedido a domicilio usa al repartidor mas cercano y luego se entrega`() = runTest {
        val resultado = repo.confirmarPedido(cliente("Diego Fuentes"), listOf(producto("Vegetariana")), "Timbre malo")
        val pedido = resultado.valor().pedido
        assertEquals(EstadoPedido.EN_CAMINO, pedido.estado)
        assertEquals("María González", pedido.repartidor?.nombre)

        repo.avanzarEstado(pedido.id, automatico = true)
        assertEquals(EstadoPedido.ENTREGADO, pedido.estado)
        assertTrue(pedido.repartidor!!.disponible)
        assertEquals(PizzeriaRepositoryMemoria.AUTOR_SEGUIMIENTO, ultimaActividad().autor)
    }

    @Test
    fun `un pedido programado queda en preparacion`() = runTest {
        val entrega = PreferenciaEntrega(TipoEntrega.DOMICILIO, LocalTime.of(20, 0), "Casa azul")
        val pedido = repo.confirmarPedido(cliente("Diego Fuentes"), listOf(producto("Vegetariana")), null, entrega).valor().pedido
        assertEquals(EstadoPedido.EN_PREPARACION, pedido.estado)
        assertNull(pedido.repartidor)
        assertEquals("Casa azul", pedido.entrega.indicaciones)
    }

    @Test
    fun `despacho a un cliente sin direccion es rechazado`() = runTest {
        val entrega = PreferenciaEntrega(TipoEntrega.DOMICILIO)
        val resultado = repo.confirmarPedido(cliente("Camila Rojas"), listOf(producto("Pepperoni")), null, entrega)
        assertTrue(resultado is Resultado.Error)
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
    fun `actualizar un pedido en preparacion cambia notas y entrega`() = runTest {
        val resultado = repo.actualizarPedido(1003, "Bien cocida", PreferenciaEntrega(TipoEntrega.RETIRO, LocalTime.of(21, 0)))
        assertTrue(resultado is Resultado.Exito)
        val pedido = repo.buscarPedido(1003)!!
        assertEquals("Bien cocida", pedido.notas)
        assertEquals(LocalTime.of(21, 0), pedido.entrega.horario)
        assertEquals(TipoActividad.PEDIDO_ACTUALIZADO, ultimaActividad().tipo)
    }

    @Test
    fun `un pedido en camino no se puede editar ni cancelar ni eliminar`() = runTest {
        val enCamino = repo.obtenerPedidos().first { it.estado == EstadoPedido.EN_CAMINO }
        assertTrue(repo.actualizarPedido(enCamino.id, "x", enCamino.entrega) is Resultado.Error)
        assertTrue(repo.cancelarPedido(enCamino.id) is Resultado.Error)
        assertTrue(repo.eliminarPedido(enCamino.id) is Resultado.Error)
        assertEquals(EstadoPedido.EN_CAMINO, enCamino.estado)
    }

    @Test
    fun `cancelar pedido devuelve los ingredientes y no suma a las ventas`() = runTest {
        val ventasAntes = repo.resumenActual().totalVendido
        val pedido = repo.confirmarPedido(cliente("Camila Rojas"), listOf(producto("Pepperoni")), null).valor().pedido
        assertEquals(6, repo.obtenerInventario()["Pepperoni"])

        assertTrue(repo.cancelarPedido(pedido.id) is Resultado.Exito)
        assertEquals(EstadoPedido.CANCELADO, pedido.estado)
        assertEquals(8, repo.obtenerInventario()["Pepperoni"])
        assertEquals(ventasAntes, repo.resumenActual().totalVendido, 0.0)
    }

    @Test
    fun `eliminar pedido en preparacion devuelve ingredientes y conserva su historial`() = runTest {
        val champinones = repo.obtenerInventario().getValue("Champiñones")
        assertTrue(repo.eliminarPedido(1003) is Resultado.Exito)
        assertNull(repo.buscarPedido(1003))
        assertEquals(champinones + 1, repo.obtenerInventario()["Champiñones"])
        assertEquals(TipoActividad.PEDIDO_ELIMINADO, repo.actividadesDePedido(1003).last().tipo)
    }

    @Test
    fun `las notas del historial se agregan editan y eliminan`() = runTest {
        val nota = repo.agregarNota(1001, "Cliente llamó para confirmar").valor()
        assertTrue(nota.esNota)

        val editada = repo.editarNota(nota.id, "Cliente confirmó por teléfono").valor()
        assertTrue(editada.editada)
        assertEquals("Cliente confirmó por teléfono", repo.actividadesDePedido(1001).last().descripcion)

        assertTrue(repo.eliminarNota(nota.id) is Resultado.Exito)
        assertTrue(repo.actividadesDePedido(1001).none { it.esNota })
        assertTrue(repo.agregarNota(1001, "  ") is Resultado.Error)
    }

    @Test
    fun `solo las notas se pueden editar`() = runTest {
        val creado = repo.actividadesDePedido(1001).first()
        assertTrue(repo.editarNota(creado.id, "otro texto") is Resultado.Error)
        assertTrue(repo.eliminarNota(creado.id) is Resultado.Error)
    }

    @Test
    fun `el historial registra al operador de la sesion`() = runTest {
        repo.establecerOperador("Caja")
        repo.reabastecerIngrediente("Piña", 5)
        assertEquals("Caja", ultimaActividad().autor)
        assertEquals(TipoActividad.INVENTARIO, ultimaActividad().tipo)
    }

    @Test
    fun `el progreso del repartidor se guarda y llega al 100 al entregar`() = runTest {
        repo.actualizarProgreso(1002, 0.5f)
        assertEquals(0.5f, repo.buscarPedido(1002)!!.progresoEntrega, 0f)
        repo.avanzarEstado(1002)
        assertEquals(1f, repo.buscarPedido(1002)!!.progresoEntrega, 0f)
        repo.actualizarProgreso(1002, 0.2f)
        assertEquals(1f, repo.buscarPedido(1002)!!.progresoEntrega, 0f)
    }

    @Test
    fun `cada cambio aumenta la version`() = runTest {
        val antes = repo.version.value
        repo.reabastecerIngrediente("Piña", 5)
        assertTrue(repo.version.value > antes)
    }

    @Test
    fun `sincronizar cuenta los pedidos activos y guarda la hora`() {
        assertEquals(4, repo.sincronizar())
        assertNotNull(repo.resumenActual().ultimaSincronizacion)
        assertEquals(TipoActividad.SINCRONIZACION, ultimaActividad().tipo)
    }

    @Test
    fun `reabastecer suma unidades`() = runTest {
        assertEquals(Resultado.Exito(9), repo.reabastecerIngrediente("Piña", 5))
        assertTrue(repo.reabastecerIngrediente("Oro", 1) is Resultado.Error)
    }
}
