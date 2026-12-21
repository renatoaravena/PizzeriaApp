package com.pizzeria.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pizzeria.data.repository.PizzeriaRepository
import com.pizzeria.utils.Resultado
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Estado de carga y mensajes que comparten todos los ViewModels
abstract class BaseViewModel : ViewModel() {

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    fun mensajeMostrado() {
        _mensaje.value = null
    }

    protected fun mostrarMensaje(texto: String) {
        _mensaje.value = texto
    }

    // una operación a la vez; un error inesperado se informa sin cerrar la app
    protected fun ejecutar(operacion: suspend () -> Unit) {
        if (_cargando.value) return
        _cargando.value = true
        viewModelScope.launch {
            try {
                operacion()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mostrarMensaje("No se pudo completar la operación (${e.message ?: e.javaClass.simpleName}). Intenta de nuevo.")
            } finally {
                _cargando.value = false
            }
        }
    }

    // vuelve a leer el repositorio cada vez que cambia su versión
    protected fun <T> PizzeriaRepository.observar(leer: PizzeriaRepository.() -> T): StateFlow<T> =
        version.map { leer() }.stateIn(viewModelScope, SharingStarted.Eagerly, leer())

    // igual que observar(), pero también cuando cambia un filtro de la pantalla
    protected fun <F, T> PizzeriaRepository.observar(filtro: StateFlow<F>, leer: PizzeriaRepository.(F) -> T): StateFlow<T> =
        combine(version, filtro) { _, f -> leer(f) }.stateIn(viewModelScope, SharingStarted.Eagerly, leer(filtro.value))

    protected fun <T> Flow<T>.estado(inicial: T): StateFlow<T> = stateIn(viewModelScope, SharingStarted.Eagerly, inicial)
}

internal fun Resultado<String>.texto(): String = when (this) {
    is Resultado.Exito -> valor
    is Resultado.Error -> mensaje
}
