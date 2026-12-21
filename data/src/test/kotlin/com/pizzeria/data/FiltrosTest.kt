package com.pizzeria.data

import com.pizzeria.data.logic.FiltroActividad
import com.pizzeria.data.logic.FiltroClientes
import com.pizzeria.data.logic.FiltroPedidos
import com.pizzeria.data.logic.OrdenClientes
import com.pizzeria.data.logic.OrdenPedidos
import com.pizzeria.data.logic.Periodo
import com.pizzeria.data.logic.contarPorEstado
import com.pizzeria.data.logic.filtrarActividades
import com.pizzeria.data.logic.filtrarClientes
import com.pizzeria.data.logic.filtrarPedidos
import com.pizzeria.data.logic.normalizar
import com.pizzeria.data.model.Actividad
import com.pizzeria.data.model.Pedido.EstadoPedido
import com.pizzeria.data.model.TipoActividad
import com.pizzeria.data.model.TipoEntrega
import com.pizzeria.data.repository.PizzeriaRepositoryMemoria
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class FiltrosTest {

    private val repo = PizzeriaRepositoryMemoria(retardoMs = 0)
    private val pedidos = repo.obtenerPedidos()
    private val clientes = repo.obtenerClientes()

    @Test
    fun `normalizar quita tildes y mayusculas`() {
        assertEquals("maria gonzalez", normalizar("  María GONZÁLEZ "))
    }

    @Test
    fun `filtrar pedidos por estado`() {
        val listos = filtrarPedidos(pedidos, FiltroPedidos(estado = EstadoPedido.LISTO))
        assertEquals(listOf(1004, 1001), listos.map { it.id })
    }

    @Test
    fun `filtrar pedidos por tipo de entrega y texto sin tildes`() {
        assertEquals(listOf(1002), filtrarPedidos(pedidos, FiltroPedidos(tipoEntrega = TipoEntrega.DOMICILIO)).map { it.id })
        assertEquals(listOf(1003), filtrarPedidos(pedidos, FiltroPedidos(texto = "valentina")).map { it.id })
        assertEquals(listOf(1004), filtrarPedidos(pedidos, FiltroPedidos(texto = "1004")).map { it.id })
    }

    @Test
    fun `ordenar pedidos`() {
        assertEquals(listOf(1001, 1002, 1003, 1004), filtrarPedidos(pedidos, FiltroPedidos(orden = OrdenPedidos.ANTIGUOS)).map { it.id })
        val porTotal = filtrarPedidos(pedidos, FiltroPedidos(orden = OrdenPedidos.MAYOR_TOTAL))
        assertEquals(1002, porTotal.first().id)
        val porCliente = filtrarPedidos(pedidos, FiltroPedidos(orden = OrdenPedidos.CLIENTE))
        assertEquals(listOf("Camila Rojas", "Camila Rojas", "Diego Fuentes", "Valentina Soto"), porCliente.map { it.cliente.nombre })
    }

    @Test
    fun `filtrar y ordenar clientes`() {
        val conPedidos = pedidos.groupingBy { it.cliente.id }.eachCount()
        val retiro = filtrarClientes(clientes, FiltroClientes(tipoEntrega = TipoEntrega.RETIRO), conPedidos)
        assertEquals(listOf("Camila Rojas", "Valentina Soto"), retiro.map { it.nombre })

        val masPedidos = filtrarClientes(clientes, FiltroClientes(orden = OrdenClientes.MAS_PEDIDOS), conPedidos)
        assertEquals("Camila Rojas", masPedidos.first().nombre)

        val desc = filtrarClientes(clientes, FiltroClientes(orden = OrdenClientes.NOMBRE_DESC), conPedidos)
        assertEquals("Valentina Soto", desc.first().nombre)

        assertEquals(listOf("Diego Fuentes"), filtrarClientes(clientes, FiltroClientes(texto = "leones"), conPedidos).map { it.nombre })
    }

    @Test
    fun `filtrar actividades por tipo periodo y texto`() {
        val hoy = LocalDate.of(2026, 11, 20)
        val lista = listOf(
            Actividad(1, LocalDateTime.of(2026, 11, 20, 13, 0), TipoActividad.NOTA, "Llamar al cliente", "Caja", 1001),
            Actividad(2, LocalDateTime.of(2026, 11, 15, 13, 0), TipoActividad.CAMBIO_ESTADO, "Pedido N°1002: En camino", "Sistema", 1002),
            Actividad(3, LocalDateTime.of(2026, 10, 1, 13, 0), TipoActividad.INVENTARIO, "Piña: +5 unidades", "Administración")
        )
        assertEquals(listOf(1), filtrarActividades(lista, FiltroActividad(periodo = Periodo.HOY), hoy).map { it.id })
        assertEquals(listOf(1, 2), filtrarActividades(lista, FiltroActividad(periodo = Periodo.SEMANA), hoy).map { it.id })
        assertEquals(listOf(3), filtrarActividades(lista, FiltroActividad(tipos = setOf(TipoActividad.INVENTARIO)), hoy).map { it.id })
        assertEquals(listOf(3), filtrarActividades(lista, FiltroActividad(texto = "pina"), hoy).map { it.id })
        assertEquals(listOf(2), filtrarActividades(lista, FiltroActividad(texto = "1002"), hoy).map { it.id })
        assertEquals(listOf(3, 2, 1), filtrarActividades(lista, FiltroActividad(recientesPrimero = false), hoy).map { it.id })
    }

    @Test
    fun `contar por estado incluye todos los estados`() {
        val conteo = contarPorEstado(pedidos)
        assertEquals(EstadoPedido.entries.size, conteo.size)
        assertEquals(2, conteo[EstadoPedido.LISTO])
        assertEquals(0, conteo[EstadoPedido.CANCELADO])
        assertTrue(conteo.values.sum() == pedidos.size)
    }
}
