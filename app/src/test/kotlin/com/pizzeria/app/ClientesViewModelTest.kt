package com.pizzeria.app

import com.pizzeria.app.viewmodel.ClientesViewModel
import com.pizzeria.app.viewmodel.FormularioCliente
import com.pizzeria.data.logic.FiltroClientes
import com.pizzeria.data.logic.OrdenClientes
import com.pizzeria.data.model.TipoEntrega
import com.pizzeria.data.repository.PizzeriaRepositoryMemoria
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ClientesViewModelTest {

    @get:Rule
    val reglaMain = ReglaMainDispatcher()

    private val repo = PizzeriaRepositoryMemoria(retardoMs = 0)
    private val viewModel by lazy { ClientesViewModel(repo) }

    private fun idDe(nombre: String) = repo.obtenerClientes().first { it.nombre == nombre }.id

    @Test
    fun `los errores del cliente aparecen mientras se escribe`() {
        assertNull(FormularioCliente().errorNombre)

        val formulario = FormularioCliente(nombre = "J4", telefono = "123", correo = "malcorreo", preferencias = "x".repeat(121))
        assertNotNull(formulario.errorNombre)
        assertNotNull(formulario.errorTelefono)
        assertNotNull(formulario.errorCorreo)
        assertNotNull(formulario.errorPreferencias)
        assertFalse(formulario.esValido)

        val corregido = FormularioCliente("Tomás Muñoz", "987654321", "tomas@correo.cl")
        assertTrue(corregido.esValido)
        assertEquals("+56 9 8765 4321", corregido.telefonoFormateado)
    }

    @Test
    fun `registrar cliente lo agrega a la lista y limpia el formulario`() {
        viewModel.editar(FormularioCliente("Tomás Muñoz", "987654321", "tomas@correo.cl", "Calle 1", "Sin aceitunas"))
        viewModel.guardar()

        val tomas = viewModel.clientes.value.first { it.nombre == "Tomás Muñoz" }
        assertEquals("Sin aceitunas", tomas.preferencias)
        assertEquals(4, viewModel.totalClientes.value)
        assertEquals(FormularioCliente(), viewModel.formulario)
        assertEquals("Cliente Tomás Muñoz registrado", viewModel.mensaje.value)
    }

    @Test
    fun `editar carga los datos y guardar los actualiza`() {
        viewModel.empezarEdicion(idDe("Diego Fuentes"))
        assertEquals("Av. Los Leones 123", viewModel.formulario.direccion)
        assertEquals(idDe("Diego Fuentes"), viewModel.formulario.editandoId)

        viewModel.editar(viewModel.formulario.copy(preferencias = "Masa gruesa"))
        viewModel.guardar()

        assertEquals("Masa gruesa", repo.buscarCliente(idDe("Diego Fuentes"))?.preferencias)
        assertNull(viewModel.formulario.editandoId)
        assertEquals(3, viewModel.totalClientes.value)
    }

    @Test
    fun `no se elimina un cliente con pedidos activos`() {
        viewModel.eliminar(idDe("Diego Fuentes"))
        assertEquals(3, viewModel.totalClientes.value)
        assertTrue(viewModel.mensaje.value!!.contains("pedidos activos"))
    }

    @Test
    fun `eliminar un cliente sin pedidos activos`() {
        viewModel.editar(FormularioCliente("Tomás Muñoz", "987654321", "tomas@correo.cl"))
        viewModel.guardar()
        viewModel.eliminar(idDe("Tomás Muñoz"))
        assertEquals(3, viewModel.totalClientes.value)
        assertTrue(viewModel.clientes.value.none { it.nombre == "Tomás Muñoz" })
    }

    @Test
    fun `buscar, filtrar y ordenar clientes`() {
        viewModel.cambiarFiltro(FiltroClientes(texto = "DIEGO"))
        assertEquals(listOf("Diego Fuentes"), viewModel.clientes.value.map { it.nombre })

        viewModel.cambiarFiltro(FiltroClientes(tipoEntrega = TipoEntrega.RETIRO, orden = OrdenClientes.NOMBRE_DESC))
        assertEquals(listOf("Valentina Soto", "Camila Rojas"), viewModel.clientes.value.map { it.nombre })

        viewModel.cambiarFiltro(FiltroClientes(orden = OrdenClientes.MAS_PEDIDOS))
        val camila = viewModel.clientes.value.first()
        assertEquals("Camila Rojas", camila.nombre)
        assertEquals(2, camila.historial.size)
    }
}
