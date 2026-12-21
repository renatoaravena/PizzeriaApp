package com.pizzeria.app

import com.pizzeria.app.viewmodel.AccesoViewModel
import com.pizzeria.app.viewmodel.FiltroHistorial
import com.pizzeria.app.viewmodel.FormularioAcceso
import com.pizzeria.app.viewmodel.PasoAcceso
import com.pizzeria.app.viewmodel.PortalClienteViewModel
import com.pizzeria.data.model.Rol
import com.pizzeria.data.model.TipoActividad
import com.pizzeria.data.repository.AutenticacionRepositoryMemoria
import com.pizzeria.data.repository.PizzeriaRepositoryMemoria
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDateTime

class AccesoViewModelTest {

    @get:Rule
    val reglaMain = ReglaMainDispatcher()

    private val repo = PizzeriaRepositoryMemoria(retardoMs = 0, reloj = { LocalDateTime.of(2026, 11, 10, 15, 0) })
    private val auth = AutenticacionRepositoryMemoria({ repo.obtenerClientes() }, retardoMs = 0)
    private val tareas = TareasFalsas()
    private val viewModel by lazy { AccesoViewModel(auth, repo, tareas) }

    @Test
    fun `el formulario valida mientras se escribe`() {
        assertFalse(FormularioAcceso().puedeIngresar)
        assertNotNull(FormularioAcceso(correo = "malo").errorCorreo)
        assertTrue(FormularioAcceso(correo = "admin@pizzeria.cl", contrasena = "x").puedeIngresar)
        assertNotNull(FormularioAcceso(nueva = "corta").errorNueva)
        assertNotNull(FormularioAcceso(nueva = "Nueva2027", confirmacion = "Nueva2028").errorConfirmacion)
    }

    @Test
    fun `ingreso correcto del personal deja la sesion y el registro`() {
        viewModel.editar(FormularioAcceso(correo = "admin@pizzeria.cl", contrasena = "Pizza2026"))
        viewModel.iniciarSesion()

        assertEquals(Rol.PERSONAL, viewModel.sesionIniciada?.rol)
        assertNull(viewModel.error)
        assertEquals(TipoActividad.SESION, repo.obtenerActividades().last().tipo)
        assertTrue(tareas.promociones.isEmpty())
    }

    @Test
    fun `un cliente recibe la promocion vigente al ingresar`() {
        viewModel.editar(FormularioAcceso(correo = "diego.fuentes@correo.cl", contrasena = "Cliente2026"))
        viewModel.iniciarSesion()

        assertEquals(Rol.CLIENTE, viewModel.sesionIniciada?.rol)
        assertEquals(listOf("Diego"), tareas.promociones)
    }

    @Test
    fun `ingreso incorrecto muestra el error y borra la contrasena`() {
        viewModel.editar(FormularioAcceso(correo = "admin@pizzeria.cl", contrasena = "Mala12345"))
        viewModel.iniciarSesion()

        assertNull(viewModel.sesionIniciada)
        assertTrue(viewModel.error!!.startsWith("Correo o contraseña incorrectos."))
        assertEquals("", viewModel.formulario.contrasena)
    }

    @Test
    fun `recuperar la contrasena paso a paso`() {
        viewModel.editar(FormularioAcceso(correo = "valentina.soto@correo.cl"))
        viewModel.irARecuperar()
        assertEquals(PasoAcceso.SOLICITAR_CODIGO, viewModel.paso)

        viewModel.solicitarCodigo()
        assertEquals(PasoAcceso.NUEVA_CONTRASENA, viewModel.paso)
        val codigo = tareas.codigos.getValue("valentina.soto@correo.cl")

        viewModel.editar(viewModel.formulario.copy(codigo = codigo, nueva = "Valen2026", confirmacion = "Valen2026"))
        viewModel.restablecer()
        assertEquals(PasoAcceso.INGRESO, viewModel.paso)

        viewModel.editar(viewModel.formulario.copy(contrasena = "Valen2026"))
        viewModel.iniciarSesion()
        assertEquals(Rol.CLIENTE, viewModel.sesionIniciada?.rol)
    }

    @Test
    fun `sin notificaciones el codigo se muestra en pantalla`() {
        val sinAvisos = AccesoViewModel(auth, repo, TareasFalsas(notificacionesActivas = false))
        sinAvisos.editar(FormularioAcceso(correo = "admin@pizzeria.cl"))
        sinAvisos.irARecuperar()
        sinAvisos.solicitarCodigo()
        assertTrue(sinAvisos.mensaje.value!!.contains("Tu código es"))
    }

    @Test
    fun `el portal muestra solo los pedidos del cliente conectado`() = runTest {
        auth.iniciarSesion("camila.rojas@correo.cl", "Cliente2026")
        val portal = PortalClienteViewModel(repo, auth)

        assertEquals("Camila Rojas", portal.cliente.value?.nombre)
        assertEquals(listOf(1004, 1001), portal.activos.value.map { it.pedido.id })
        assertNotNull(portal.promocion.value)

        repo.agregarNota(1001, "Nota interna del local")
        assertTrue(portal.activos.value.flatMap { it.eventos }.none { it.descripcion == "Nota interna del local" })

        repo.avanzarEstado(1001)
        assertEquals(listOf(1001), portal.historial.value.map { it.pedido.id })
        portal.cambiarFiltro(FiltroHistorial.CANCELADOS)
        assertTrue(portal.historial.value.isEmpty())

        portal.cerrarSesion()
        assertNull(auth.sesion.value)
    }
}
