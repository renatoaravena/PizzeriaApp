package com.pizzeria.data.repository

import com.pizzeria.data.model.Sesion
import com.pizzeria.utils.Resultado
import kotlinx.coroutines.flow.StateFlow

interface AutenticacionRepository {

    val sesion: StateFlow<Sesion?>

    suspend fun iniciarSesion(correo: String, contrasena: String): Resultado<Sesion>

    // entrega el código que en producción llegaría por correo; null si el correo no tiene cuenta
    suspend fun solicitarCodigo(correo: String): Resultado<String?>

    suspend fun restablecerContrasena(correo: String, codigo: String, nueva: String, confirmacion: String): Resultado<String>

    fun cerrarSesion()
}
