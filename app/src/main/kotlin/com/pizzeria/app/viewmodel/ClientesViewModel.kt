package com.pizzeria.app.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.pizzeria.data.logic.FiltroClientes
import com.pizzeria.data.logic.filtrarClientes
import com.pizzeria.data.repository.DatosCliente
import com.pizzeria.data.repository.MAX_PREFERENCIAS
import com.pizzeria.data.repository.PizzeriaRepository
import com.pizzeria.utils.Resultado
import com.pizzeria.utils.formatearTelefono
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.pizzeria.utils.errorCorreo as validarCorreo
import com.pizzeria.utils.errorNombre as validarNombre
import com.pizzeria.utils.errorTelefono as validarTelefono

// editandoId != null: el formulario modifica a ese cliente en vez de crear uno
data class FormularioCliente(
    val nombre: String = "",
    val telefono: String = "",
    val correo: String = "",
    val direccion: String = "",
    val preferencias: String = "",
    val editandoId: Int? = null
) {
    // un campo vacío no se marca en rojo hasta que el usuario escribe algo
    val errorNombre: String? get() = nombre.takeIf { it.isNotEmpty() }?.let(::validarNombre)
    val errorTelefono: String? get() = telefono.takeIf { it.isNotEmpty() }?.let(::validarTelefono)
    val errorCorreo: String? get() = correo.takeIf { it.isNotEmpty() }?.let(::validarCorreo)
    val errorPreferencias: String?
        get() = "Máximo $MAX_PREFERENCIAS caracteres".takeIf { preferencias.length > MAX_PREFERENCIAS }
    val telefonoFormateado: String? get() = formatearTelefono(telefono)

    val esValido: Boolean
        get() = validarNombre(nombre) == null && validarTelefono(telefono) == null &&
                validarCorreo(correo) == null && errorPreferencias == null

    fun aDatos() = DatosCliente(nombre, telefono, correo, direccion, preferencias)
}

class ClientesViewModel(private val repo: PizzeriaRepository) : BaseViewModel() {

    private val _filtro = MutableStateFlow(FiltroClientes())
    val filtro: StateFlow<FiltroClientes> = _filtro.asStateFlow()

    val clientes: StateFlow<List<ClienteUi>> = repo.observar(filtro) { f ->
        val pedidos = obtenerPedidos().groupBy { it.cliente.id }
        filtrarClientes(obtenerClientes(), f, pedidos.mapValues { it.value.size })
            .map { it.aUi(pedidos[it.id].orEmpty()) }
    }

    val totalClientes: StateFlow<Int> = repo.observar { obtenerClientes().size }

    var formulario by mutableStateOf(FormularioCliente())
        private set

    fun editar(nuevo: FormularioCliente) {
        formulario = nuevo
    }

    fun cambiarFiltro(nuevo: FiltroClientes) {
        _filtro.value = nuevo
    }

    fun empezarEdicion(id: Int) {
        val cliente = repo.buscarCliente(id) ?: return mostrarMensaje("El cliente ya no existe.")
        val direccion = if (cliente.esRetiroEnLocal) "" else cliente.direccion
        formulario = FormularioCliente(cliente.nombre, cliente.telefono, cliente.correo, direccion, cliente.preferencias, id)
    }

    fun cancelarEdicion() {
        formulario = FormularioCliente()
    }

    fun guardar() {
        val datos = formulario
        if (!datos.esValido) return
        ejecutar {
            val id = datos.editandoId
            if (id == null) {
                when (val resultado = repo.registrarCliente(datos.aDatos())) {
                    is Resultado.Exito -> {
                        val (cliente, esNuevo) = resultado.valor
                        formulario = FormularioCliente()
                        mostrarMensaje(if (esNuevo) "Cliente ${cliente.nombre} registrado" else "${cliente.nombre} ya estaba registrado")
                    }
                    is Resultado.Error -> mostrarMensaje(resultado.mensaje)
                }
            } else {
                when (val resultado = repo.actualizarCliente(id, datos.aDatos())) {
                    is Resultado.Exito -> {
                        formulario = FormularioCliente()
                        mostrarMensaje("Datos de ${resultado.valor.nombre} actualizados")
                    }
                    is Resultado.Error -> mostrarMensaje(resultado.mensaje)
                }
            }
        }
    }

    fun eliminar(id: Int) = ejecutar {
        val resultado = repo.eliminarCliente(id)
        if (resultado is Resultado.Exito && formulario.editandoId == id) formulario = FormularioCliente()
        mostrarMensaje(resultado.texto())
    }
}
