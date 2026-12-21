package com.pizzeria.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.pizzeria.data.model.Rol
import com.pizzeria.data.model.Sesion
import com.pizzeria.data.model.TipoActividad
import com.pizzeria.data.repository.AutenticacionRepository
import com.pizzeria.data.repository.PizzeriaRepository
import com.pizzeria.utils.Resultado
import com.pizzeria.utils.errorContrasena
import com.pizzeria.utils.errorCorreo

enum class PasoAcceso { INGRESO, SOLICITAR_CODIGO, NUEVA_CONTRASENA }

data class FormularioAcceso(
    val correo: String = "",
    val contrasena: String = "",
    val codigo: String = "",
    val nueva: String = "",
    val confirmacion: String = ""
) {
    // un campo vacío no se marca en rojo hasta que el usuario escribe algo
    val errorCorreo: String? get() = correo.takeIf { it.isNotEmpty() }?.let(::errorCorreo)
    val errorNueva: String? get() = nueva.takeIf { it.isNotEmpty() }?.let(::errorContrasena)
    val errorConfirmacion: String?
        get() = "Las contraseñas no coinciden.".takeIf { confirmacion.isNotEmpty() && confirmacion != nueva }

    val puedeIngresar: Boolean get() = errorCorreo(correo) == null && contrasena.isNotBlank()
    val puedePedirCodigo: Boolean get() = errorCorreo(correo) == null
    val puedeRestablecer: Boolean
        get() = codigo.length == 6 && errorContrasena(nueva) == null && nueva == confirmacion
}

class AccesoViewModel(
    private val auth: AutenticacionRepository,
    private val repo: PizzeriaRepository,
    private val tareas: TareasSegundoPlano
) : BaseViewModel() {

    var paso by mutableStateOf(PasoAcceso.INGRESO)
        private set

    var formulario by mutableStateOf(FormularioAcceso())
        private set

    // error que se muestra bajo el formulario hasta que el usuario corrige
    var error by mutableStateOf<String?>(null)
        private set

    // la Activity lo usa para abrir la pantalla que corresponde al rol
    var sesionIniciada by mutableStateOf<Sesion?>(null)
        private set

    val sesionActual: Sesion? get() = auth.sesion.value

    fun editar(nuevo: FormularioAcceso) {
        formulario = nuevo
        error = null
    }

    fun iniciarSesion() {
        val datos = formulario
        if (!datos.puedeIngresar) return
        ejecutar {
            when (val resultado = auth.iniciarSesion(datos.correo, datos.contrasena)) {
                is Resultado.Exito -> {
                    val sesion = resultado.valor
                    repo.registrarActividad(TipoActividad.SESION, "Inicio de sesión de ${sesion.nombre} (${sesion.rol.descripcion})")
                    if (sesion.rol == Rol.CLIENTE && repo.resumenActual().promocionVigente) {
                        tareas.anunciarPromocion(sesion.nombre.substringBefore(' '))
                    }
                    formulario = FormularioAcceso()
                    sesionIniciada = sesion
                }
                is Resultado.Error -> {
                    formulario = datos.copy(contrasena = "")
                    error = resultado.mensaje
                    repo.registrarActividad(TipoActividad.SESION, "Intento de ingreso fallido con ${datos.correo.trim().lowercase()}")
                }
            }
        }
    }

    fun navegacionRealizada() {
        sesionIniciada = null
    }

    fun irARecuperar() {
        formulario = FormularioAcceso(correo = formulario.correo)
        error = null
        paso = PasoAcceso.SOLICITAR_CODIGO
    }

    fun volverAlIngreso() {
        formulario = FormularioAcceso(correo = formulario.correo)
        error = null
        paso = PasoAcceso.INGRESO
    }

    // la respuesta no revela si el correo tiene cuenta
    fun solicitarCodigo() {
        val datos = formulario
        if (!datos.puedePedirCodigo) return
        ejecutar {
            when (val resultado = auth.solicitarCodigo(datos.correo)) {
                is Resultado.Exito -> {
                    val codigo = resultado.valor
                    val notificado = codigo == null || tareas.enviarCodigo(datos.correo.trim().lowercase(), codigo)
                    mostrarMensaje(
                        if (notificado) "Si el correo está registrado, recibirás un código de 6 dígitos."
                        else "Activa las notificaciones para recibir códigos. Tu código es $codigo."
                    )
                    paso = PasoAcceso.NUEVA_CONTRASENA
                }
                is Resultado.Error -> error = resultado.mensaje
            }
        }
    }

    fun restablecer() {
        val datos = formulario
        if (!datos.puedeRestablecer) return
        ejecutar {
            when (val resultado = auth.restablecerContrasena(datos.correo, datos.codigo, datos.nueva, datos.confirmacion)) {
                is Resultado.Exito -> {
                    repo.registrarActividad(TipoActividad.SESION, "Contraseña restablecida para ${datos.correo.trim().lowercase()}")
                    formulario = FormularioAcceso(correo = datos.correo)
                    paso = PasoAcceso.INGRESO
                    mostrarMensaje(resultado.valor)
                }
                is Resultado.Error -> error = resultado.mensaje
            }
        }
    }
}
