package com.pizzeria.app

import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking

// las pantallas del personal y del cliente exigen una sesión iniciada
object Sesiones {

    private val app get() = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as PizzeriaApplication

    fun personal() = iniciar("admin@pizzeria.cl", "Pizza2026")

    fun cliente() = iniciar("camila.rojas@correo.cl", "Cliente2026")

    fun cerrar() = app.autenticacion.cerrarSesion()

    private fun iniciar(correo: String, contrasena: String) = runBlocking {
        app.autenticacion.iniciarSesion(correo, contrasena)
        Unit
    }
}
