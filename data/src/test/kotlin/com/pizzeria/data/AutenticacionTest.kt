package com.pizzeria.data

import com.pizzeria.data.model.Cliente
import com.pizzeria.data.model.Rol
import com.pizzeria.data.repository.AutenticacionRepositoryMemoria
import com.pizzeria.data.repository.BLOQUEO_MS
import com.pizzeria.data.repository.VIGENCIA_CODIGO_MS
import com.pizzeria.utils.Resultado
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutenticacionTest {

    private var ahora = 1_000_000L
    private val clientes = mutableListOf(
        Cliente(1, "Camila Rojas", "+56 9 1234 5678", "camila.rojas@correo.cl", Cliente.DIRECCION_RETIRO),
        Cliente(3, "Valentina Soto", "+56 9 3456 7890", "valentina.soto@correo.cl", Cliente.DIRECCION_RETIRO)
    )
    private val auth = AutenticacionRepositoryMemoria({ clientes.toList() }, retardoMs = 0, reloj = { ahora })

    private fun Resultado<*>.mensaje() = (this as Resultado.Error).mensaje

    @Test
    fun `el personal inicia sesion con su contrasena`() = runTest {
        val resultado = auth.iniciarSesion(" ADMIN@pizzeria.cl ", "Pizza2026")
        val sesion = (resultado as Resultado.Exito).valor
        assertEquals(Rol.PERSONAL, sesion.rol)
        assertEquals(sesion, auth.sesion.value)

        auth.cerrarSesion()
        assertNull(auth.sesion.value)
    }

    @Test
    fun `el cliente inicia sesion y queda ligado a su ficha`() = runTest {
        val sesion = (auth.iniciarSesion("camila.rojas@correo.cl", "Cliente2026") as Resultado.Exito).valor
        assertEquals(Rol.CLIENTE, sesion.rol)
        assertEquals(1, sesion.clienteId)
    }

    @Test
    fun `correo inexistente y clave incorrecta dan el mismo mensaje`() = runTest {
        val inexistente = auth.iniciarSesion("nadie@correo.cl", "Pizza2026").mensaje()
        val incorrecta = auth.iniciarSesion("admin@pizzeria.cl", "Otra12345").mensaje()
        assertEquals("Correo o contraseña incorrectos.", inexistente)
        assertTrue(incorrecta.startsWith(inexistente))
        assertNull(auth.sesion.value)
    }

    @Test
    fun `tres intentos fallidos bloquean la cuenta por un tiempo`() = runTest {
        repeat(3) { auth.iniciarSesion("caja@pizzeria.cl", "Mala12345") }
        assertTrue(auth.iniciarSesion("caja@pizzeria.cl", "Caja2026").mensaje().contains("bloqueada"))

        ahora += BLOQUEO_MS + 1
        assertTrue(auth.iniciarSesion("caja@pizzeria.cl", "Caja2026") is Resultado.Exito)
    }

    @Test
    fun `recuperar la contrasena con el codigo`() = runTest {
        val codigo = (auth.solicitarCodigo("admin@pizzeria.cl") as Resultado.Exito).valor!!
        val resultado = auth.restablecerContrasena("admin@pizzeria.cl", codigo, "Nueva2027", "Nueva2027")
        assertTrue(resultado is Resultado.Exito)
        assertTrue(auth.iniciarSesion("admin@pizzeria.cl", "Pizza2026") is Resultado.Error)
        assertTrue(auth.iniciarSesion("admin@pizzeria.cl", "Nueva2027") is Resultado.Exito)
    }

    @Test
    fun `un cliente sin contrasena la crea con la recuperacion`() = runTest {
        assertTrue(auth.iniciarSesion("valentina.soto@correo.cl", "Cliente2026").mensaje().contains("aún no tiene contraseña"))
        val codigo = (auth.solicitarCodigo("valentina.soto@correo.cl") as Resultado.Exito).valor!!
        auth.restablecerContrasena("valentina.soto@correo.cl", codigo, "Valen2026", "Valen2026")
        assertEquals(3, (auth.iniciarSesion("valentina.soto@correo.cl", "Valen2026") as Resultado.Exito).valor.clienteId)
    }

    @Test
    fun `solicitar codigo para un correo desconocido no lo revela`() = runTest {
        assertEquals(Resultado.Exito(null), auth.solicitarCodigo("nadie@correo.cl"))
    }

    @Test
    fun `el codigo vence y tiene intentos limitados`() = runTest {
        auth.solicitarCodigo("admin@pizzeria.cl")
        repeat(2) { assertTrue(auth.restablecerContrasena("admin@pizzeria.cl", "000000", "Nueva2027", "Nueva2027").mensaje().contains("incorrecto")) }
        assertTrue(auth.restablecerContrasena("admin@pizzeria.cl", "000000", "Nueva2027", "Nueva2027").mensaje().contains("demasiadas"))

        val codigo = (auth.solicitarCodigo("admin@pizzeria.cl") as Resultado.Exito).valor!!
        ahora += VIGENCIA_CODIGO_MS + 1
        assertTrue(auth.restablecerContrasena("admin@pizzeria.cl", codigo, "Nueva2027", "Nueva2027").mensaje().contains("venció"))
    }

    @Test
    fun `la nueva contrasena debe ser segura y coincidir`() = runTest {
        val codigo = (auth.solicitarCodigo("admin@pizzeria.cl") as Resultado.Exito).valor!!
        assertTrue(auth.restablecerContrasena("admin@pizzeria.cl", codigo, "corta", "corta") is Resultado.Error)
        assertEquals("Las contraseñas no coinciden.", auth.restablecerContrasena("admin@pizzeria.cl", codigo, "Nueva2027", "Nueva2028").mensaje())
    }

    @Test
    fun `un cliente eliminado ya no puede ingresar`() = runTest {
        clientes.removeAll { it.id == 1 }
        assertTrue(auth.iniciarSesion("camila.rojas@correo.cl", "Cliente2026") is Resultado.Error)
    }
}
